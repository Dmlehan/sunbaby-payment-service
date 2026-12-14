package edu.sunbaby.sms.payment.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "sunbaby-student-service")
public interface StudentServiceClient {

    @GetMapping("/internal/v1/students/{studentId}")
    @CircuitBreaker(name = "studentServiceCB")
    InternalStudentDto getStudent(@PathVariable("studentId") String studentId);

    @GetMapping("/internal/v1/students/active-summary")
    @CircuitBreaker(name = "studentServiceCB")
    List<InternalStudentDto> getActiveStudentsSummary();
}
