package com.server.server.service;


import com.server.server.domain.RoleType;
import com.server.server.dto.AddressResponseDTO;
import com.server.server.dto.UserDTO;
import com.server.server.entity.Role;
import com.server.server.entity.User;
import com.server.server.exception.ApiException;
import com.server.server.repository.RoleRepo;
import com.server.server.repository.UserRepo;
import com.server.server.specification.UserDetailsSpecification;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {
    private final EmailService emailService;
    private final UserRepo userRepo;
    private final RoleRepo roleRepo;


    //Update role of user
    @Transactional
    public UserDTO updateRole(Long userId, List<RoleType> roles) {
        User user = userRepo.findById(userId)
                .orElseThrow(() ->
                        new ApiException("User not found", HttpStatus.NOT_FOUND));
        List<Role> rolesToAssign = roleRepo.findAllByNameIn(roles);

        if (!roles.isEmpty()) {

            // Check if all roles exist
            if (rolesToAssign.size() != roles.stream()
                    .distinct()
                    .count()) {
                throw new ApiException(
                        "One or more roles not found",
                        HttpStatus.NOT_FOUND);
            }
            // Preserve existing roles
            for (Role role : rolesToAssign) {
                boolean alreadyAssigned = user.getRoles()
                        .stream()
                        .anyMatch(existingRole ->
                                existingRole.getName() == role.getName());

                if (!alreadyAssigned) {
                    user.getRoles()
                            .add(role);
                }
            }
        } else {
            user.setRoles(user.getRoles()
                    .stream()
                    .filter(role -> role.getName() == RoleType.USER)
                    .collect(Collectors.toList())
            );
        }
        return toUserDetailsResponseDTO(userRepo.save(user));
    }

    //Get all users
    public Page<UserDTO> getAllUsers(Long userId, String keyword, RoleType roleType, Boolean isActive, Pageable pageable) {
        Specification<User> spec = UserDetailsSpecification.search(keyword)
                .and(UserDetailsSpecification.isActive(isActive))
                .and(UserDetailsSpecification.notEqualUserId(userId));

        if (roleType != null) {
            Role role = roleRepo.findByName(roleType)
                    .orElseThrow(() ->
                            new ApiException("Role not found", HttpStatus.NOT_FOUND));

            spec = spec.and(UserDetailsSpecification.hasRole(role));
        }

        return userRepo.findAll(spec, pageable)

                .map(this::toUserDetailsResponseDTO);

    }

    //Get current user details
    public UserDTO getCurrentUserDetails(Long userId) {
        System.out.println("Fetching details for userId: " + userId);
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));
        System.out.println("user" + user.getEmail());
        return toUserDetailsResponseDTO(user);
    }

    //Convert user entity to user details response dto
    public UserDTO toUserDetailsResponseDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .addresses(user.getAddresses()
                        .stream()
                        .map(address -> AddressResponseDTO.builder()
                                .state(address.getState())
                                .locality(address.getLocality())
                                .city(address.getCity())
                                .state(address.getState())
                                .zipCode(address.getZipCode())
                                .build())
                        .toList()
                )
                .googleLinked(user.isGoogleLinked())
                .active(user.isActive())
                .avatar(user.getAvatar())
                .joinedAt(user.getCreatedAt())
                .roles(user.getRoles()
                        .stream()
                        .map(role -> role.getName()
                                .toString())
                        .toList()
                )
                .joinedAt(user.getCreatedAt())
                .build();
    }

    //Request email change
    public void requestEmailChange(Long userId, String newEmail) {
        emailService.sendEmailChangeOtp(userId, newEmail);
    }

    //Verify email change
    public void verifyEmailChange(Long userId, String otp) {
        emailService.verifyEmailChangeOtp(userId, otp);
    }

    //Update user status (active/inactive)
    @Transactional
    public UserDTO updateStatus(Long userId, boolean active) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));

        user.setActive(active);
        return toUserDetailsResponseDTO(userRepo.save(user));
    }

    // Update current user's avatar
    @Transactional
    public UserDTO updateAvatar(Long userId, String avatar) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException(
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        if (avatar == null || avatar.isBlank()) {
            throw new ApiException(
                    "Avatar URL is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        user.setAvatar(avatar);

        return toUserDetailsResponseDTO(userRepo.save(user));
    }
}
