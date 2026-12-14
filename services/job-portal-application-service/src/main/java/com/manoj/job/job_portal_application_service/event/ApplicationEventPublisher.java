package com.manoj.job.job_portal_application_service.event;

import com.manoj.job.domain.ApplicationStatus;
import com.manoj.job.dto.response.CompanyResponse;
import com.manoj.job.dto.response.JobResponse;
import com.manoj.job.dto.response.UserResponse;
import com.manoj.job.event.ApplicationStatusChangedEvent;
import com.manoj.job.job_portal_application_service.client.CompanyClient;
import com.manoj.job.job_portal_application_service.client.JobClient;
import com.manoj.job.job_portal_application_service.client.UserClient;
import com.manoj.job.job_portal_application_service.model.Application;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ApplicationEventPublisher {
    public static final String TOPIC = "application.status.changed";

    private  KafkaTemplate<String, Object> kafkaTemplate;

    private UserClient userClient;
    private JobClient jobClient;
    private CompanyClient companyClient;

    public void publishStatusChange(Application app,
                                    ApplicationStatus oldStatus,
                                    ApplicationStatus newStatus,
                                    String note){

      try{
          UserResponse candidate = userClient.getByUserId(app.getCandidateId());
          JobResponse jobResponse = jobClient.getJobById(app.getJobId());
          CompanyResponse companyResponse = companyClient.getCompanyById(app.getCompanyId());

          ApplicationStatusChangedEvent event = ApplicationStatusChangedEvent.builder()
                  .applicationId(app.getId())
                  .candidateId(app.getCandidateId())
                  .candidateEmail(candidate.getEmail())
                  .candidateName(candidate.getFullName())
                  .oldStatus(oldStatus)
                  .newStatus(app.getStatus())
                  .note(note)
                  .jobTitle(jobResponse.getTitle())
                  .companyName(companyResponse.getName())
                  .changedAt(LocalDateTime.now())
                  .build();
          kafkaTemplate.send(TOPIC,String.valueOf(app.getId()),event);
      }catch (Exception e){
          System.out.println("Error in PublishStatusChange ------------------"+e.getMessage());
      }
    }
}
