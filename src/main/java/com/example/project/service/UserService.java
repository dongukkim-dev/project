package com.example.project.service;

import com.example.project.domain.Grade;
import com.example.project.domain.Role;
import com.example.project.domain.User;
import com.example.project.dto.UpdateUserRequest;
import com.example.project.dto.signup.SignUpRequest;
import com.example.project.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public Long save(SignUpRequest request) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        validationDuplicateUser(request);

        return userRepository.save(User.builder()
                .email(request.getEmail())
                .name(request.getName())
                .password(encoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .gender(request.getGender())
                .grade(Grade.BRONZE)
                .point(0)
                .role(signUpRole(request.getRole()))
                .build()).getId();
    }

    //가입으로는 일반 회원과 가맹점만 만들 수 있다. 값이 없으면 일반 회원
    private Role signUpRole(Role requested) {
        if (requested == Role.ROLE_ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "선택할 수 없는 권한입니다.");
        }
        return requested == null ? Role.ROLE_USER : requested;
    }

    @Transactional
    public User update(String email, UpdateUserRequest request) {
        User user = findByEmail(email);

        user.updateUser(request.getName(), request.getPhone(), request.getAddress(), request.getDetail());

        return user;
    }

    @Transactional
    public void delete(String email) {
        User user = findByEmail(email);

        user.deletedChange();
    }

    public User findById(Long memberId) {
        return userRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Unexpected member"));
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Unexpected user" + email));
    }

    public List<User> findMembers() {
        return userRepository.findAll();
    }

    private void validationDuplicateUser(SignUpRequest request) {
        //값이 없으면 회원 가입을 진행하고 값이 있으면 중복 예외를 던져야 한다.
        Optional<User> user = userRepository.findByEmail(request.getEmail());
        if (user.isPresent()) {
            throw new IllegalStateException("이미 존재하는 회원입니다.");
        }
    }
}
