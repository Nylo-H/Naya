package com.beautyplatform.users.application;

import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import com.beautyplatform.users.presentation.dto.UpdateUserRequest;
import com.beautyplatform.users.presentation.dto.UserResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(User user) {
        return UserResponse.from(user);
    }

    public UserResponse updateProfile(User user, UpdateUserRequest request) {
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        if (request.phoneNumber() != null) {
            user.setPhoneNumber(request.phoneNumber());
        }
        User saved = userRepository.save(user);
        return UserResponse.from(saved);
    }
}
