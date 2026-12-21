package com.manoj.job.job_portal_application_service.service.impl;

import com.manoj.job.domain.ApplicationStatus;
import com.manoj.job.dto.response.*;
import com.manoj.job.job_portal_application_service.client.CompanyClient;
import com.manoj.job.job_portal_application_service.client.JobClient;
import com.manoj.job.job_portal_application_service.client.ResumeClient;
import com.manoj.job.job_portal_application_service.client.UserClient;
import com.manoj.job.job_portal_application_service.event.ApplicationEventPublisher;
import com.manoj.job.job_portal_application_service.mapper.ApplicationMapper;
import com.manoj.job.job_portal_application_service.model.Application;
import com.manoj.job.job_portal_application_service.model.ApplicationNote;
import com.manoj.job.job_portal_application_service.payload.CompanyApplicationFilterRequest;
import com.manoj.job.job_portal_application_service.payload.CreateApplicationRequest;
import com.manoj.job.job_portal_application_service.payload.WithDrawnApplicationRequest;
import com.manoj.job.job_portal_application_service.repo.ApplicationNoteRepo;
import com.manoj.job.job_portal_application_service.repo.ApplicationRepo;
import com.manoj.job.job_portal_application_service.repo.ApplicationSpecification;
import com.manoj.job.job_portal_application_service.service.ApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApplicationServiceImpl implements ApplicationService {

    @Autowired
    private ApplicationRepo applicationRepo;

    @Autowired
    private ApplicationNoteRepo applicationNoteRepo;

    @Autowired
    private JobClient jobClient;

    @Autowired
    private ResumeClient resumeClient;

    @Autowired
    private CompanyClient companyClient;

    @Autowired
    private UserClient userClient;

    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;

    @Override
    public ApplicationResponse createApplication(Long candidateId, CreateApplicationRequest request) throws Exception {
        if(applicationRepo.existsByCandidateIdAndJobId(candidateId,request.getJobId()))
            throw new Exception("you have already applied");


        JobResponse jobResponse = jobClient.getJobById(request.getJobId());
        Long companyId = jobResponse.getCompanyResponse().getId();
        System.out.println(jobResponse.getEmployerId());
        Long employeeId = jobResponse.getEmployerId();

        ResumeResponse resumeResponse = resumeClient.getResumeById(request.getResumeId(),candidateId);

        Application application = ApplicationMapper.toEntity(request,candidateId,companyId,employeeId);

        Application savedApplication = applicationRepo.save(application);

//        todo : AI screening runs in a background thread, no callback needed

        return buildFullResponse(application);
    }

    @Override
    public ApplicationResponse getApplicationById(Long id) throws Exception {
        Application application = getApplicationEntity(id);
        return buildFullResponse(application);
    }

    @Override
    public List<ApplicationResponse> getMyApplications(Long candidateId) {
        return applicationRepo.findByCandidateId(candidateId).stream().map(this::buildFullResponse).toList();
    }

    @Override
    public List<ApplicationResponse> getApplicationsForJob(Long jobId) {
        return applicationRepo.findByJobId(jobId).stream().map(this::buildFullResponse).toList();
    }

    @Override
    public List<ApplicationResponse> getApplicationsForCompany(Long userId, CompanyApplicationFilterRequest filter) {

        Long companyId = companyClient.getCompanyByOwnerId(userId).getId();
        Sort sort = buildSort(filter.getSortBy());
        return applicationRepo.findAll(ApplicationSpecification.forCompanyWithFilters(
                companyId,
                filter.getJobId(),
                filter.getApplicationStatus(),
                filter.getIsStarred(),
                filter.getAiShortListStatus(),
                filter.getMinAiScore()
        ),sort).stream().map(this::buildFullResponse).toList();
    }



    @Override
    public ApplicationResponse updateStatus(Long applicationId, Long employerId, ApplicationStatus status) throws Exception {
        Application application = getApplicationEntity(applicationId);
        ApplicationStatus oldStatus = application.getStatus();
        assertEmployer(application,employerId);
        if(application.getStatus() == ApplicationStatus.WITHDRAWN)
            throw new Exception("Candidate have already withdrawn");
        application.setStatus(status);
        Application savedApplication = applicationRepo.save(application);

        applicationEventPublisher.publishStatusChange(application,oldStatus,status,"Your application status get Changed");
        return buildFullResponse(savedApplication);
    }

    @Override
    public ApplicationResponse withDraw(Long applicationId, Long candidateId, WithDrawnApplicationRequest request) throws Exception {
        Application application = getApplicationEntity(applicationId);
        assertCandidate(application,candidateId);
        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setWithdrawnReason(request.getReason());
        Application savedApplication = applicationRepo.save(application);
        return buildFullResponse(savedApplication);
    }

    @Override
    public ApplicationResponse toggleStar(Long applicationId, Long employerId) throws Exception {
        Application application = getApplicationEntity(applicationId);
        assertEmployer(application,employerId);

        application.setIsStarred(application.getIsStarred());
        Application savedApplication = applicationRepo.save(application);
        return buildFullResponse(savedApplication);
    }

    @Override
    public Application getApplicationEntity(Long id) throws Exception {
        return applicationRepo.findById(id).orElseThrow(() -> new Exception("application not found"));
    }

    @Override
    public void deleteApplication(Long applicationId, Long candidateId) throws Exception {
        Application application = getApplicationEntity(applicationId);
        assertCandidate(application,candidateId);
        applicationRepo.delete(application);

    }

    public ApplicationResponse buildFullResponse(Application application){

        JobResponse jobResponse = jobClient.getJobById(application.getJobId());
        CompanyResponse companyResponse = companyClient.getCompanyById(application.getCompanyId());
        UserResponse userResponse = userClient.getByUserId(application.getCandidateId());
        List<ApplicationNote> notes = applicationNoteRepo.findByApplicationId(application.getId());
        return ApplicationMapper.toResponse(application,
                notes,
                jobResponse,
                companyResponse,
                userResponse);
    }

    private Sort buildSort(String sortBy) {
        if("AI_SCORE_DESC".equals(sortBy)){
            return Sort.by(Sort.Order.desc("aiScore").with(Sort.NullHandling.NULLS_LAST));
        }
        else if("AI_SCORE_ASC".equals(sortBy)){
            return Sort.by(Sort.Order.asc("aiScore").with(Sort.NullHandling.NULLS_FIRST));
        }
        return Sort.by(Sort.Direction.DESC,"appliedAt");
    }

    private void assertEmployer(Application application, Long employerId) throws Exception {
        if(!application.getEmployerId().equals(employerId))
            throw new Exception("You are not the employer for this application");
    }
    private void assertCandidate(Application application, Long candidateId) throws Exception {
        if(!application.getCandidateId().equals(candidateId))
            throw new Exception("You are not the owner of the application");
    }

}
