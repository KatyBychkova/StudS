package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.Profile;
import com.kmp.mephi.studsys.entity.User;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.ProfileRepository;
import com.kmp.mephi.studsys.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {
    private final ProfileRepository profileRepo;
    private final UserRepository userRepo;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @Transactional
    public Profile upsert(Long userId, String bio, String avatarUrl) {
        access.requireSelfOrAdmin(userId);
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        Profile profile = profileRepo.findByUser_Id(userId)
                .orElseGet(() -> Profile.builder().user(user).build());
        profile.setBio(bio);
        profile.setAvatarUrl(avatarUrl);
        user.setProfile(profile);
        return profileRepo.save(profile);
    }

    @Transactional(readOnly = true)
    public Profile getByUser(Long userId) {
        access.requireSelfOrAdmin(userId);
        if (!userRepo.existsById(userId)) throw new NotFoundException("User not found: " + userId);
        return profileRepo.findByUser_Id(userId)
                .orElseThrow(() -> new NotFoundException("Profile not found for user: " + userId));
    }

    @Transactional
    public void delete(Long userId) {
        Profile profile = getByUser(userId);
        profile.getUser().setProfile(null);
        profileRepo.delete(profile);
    }
}
