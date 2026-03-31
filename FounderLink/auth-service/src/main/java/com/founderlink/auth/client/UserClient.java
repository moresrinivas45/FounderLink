package com.founderlink.auth.client;

import com.founderlink.auth.dto.UserProfileRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;

@FeignClient(name = "USER-SERVICE")
public interface UserClient {

    @PostMapping("/users")
    ResponseEntity<Object> createProfile(@RequestBody UserProfileRequest request);
}
