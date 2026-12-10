package com.hofaabasics.storefront.users.application;

import com.hofaabasics.storefront.users.domain.Profile;
import com.hofaabasics.storefront.users.domain.port.out.Profiles;
import org.springframework.stereotype.Service;

@Service
public class MyProfileService {

    private final Profiles profiles;

    public MyProfileService(Profiles profiles) { this.profiles = profiles; }

    /** subject, name and email all come from the caller's verified token, never from the request body. */
    public Profile me(String subject, String displayName, String email) {
        return profiles.findOrCreate(new Profile(subject, displayName, email));
    }
}