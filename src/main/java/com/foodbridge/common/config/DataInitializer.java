package com.foodbridge.common.config;

import java.time.Clock;
import java.time.Instant;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.organization.Organization;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDemoData(
        UserRepository userRepository,
        OrganizationRepository organizationRepository,
        PasswordEncoder passwordEncoder,
        Clock clock
    ) {
        return args -> {
            Instant now = clock.instant();

            // 1. Donor Demo User & Org
            if (!userRepository.existsByEmailIgnoreCase("donor@foodbridge.org")) {
                Organization donorOrg = new Organization(
                    "Apex Supermarket & Caterers",
                    OrganizationType.DONOR_ORG,
                    "Vijayawada Central",
                    "contact@apexsurplus.org",
                    now
                );
                donorOrg.updateVerification(VerificationStatus.APPROVED, now);
                donorOrg = organizationRepository.save(donorOrg);

                User donorUser = new User(
                    "Ravi Donor",
                    "donor@foodbridge.org",
                    passwordEncoder.encode("password123"),
                    UserRole.DONOR,
                    donorOrg.getId(),
                    now
                );
                userRepository.save(donorUser);
            }

            // 2. Recipient Demo User & Org
            if (!userRepository.existsByEmailIgnoreCase("recipient@foodbridge.org")) {
                Organization recipientOrg = new Organization(
                    "Hope Community Kitchen NGO",
                    OrganizationType.RECIPIENT_ORG,
                    "Visakhapatnam MVP",
                    "help@hopekitchengo.org",
                    now
                );
                recipientOrg.updateVerification(VerificationStatus.APPROVED, now);
                recipientOrg = organizationRepository.save(recipientOrg);

                User recipientUser = new User(
                    "Priya Recipient",
                    "recipient@foodbridge.org",
                    passwordEncoder.encode("password123"),
                    UserRole.RECIPIENT,
                    recipientOrg.getId(),
                    now
                );
                userRepository.save(recipientUser);
            }

            // 3. Volunteer Demo User
            if (!userRepository.existsByEmailIgnoreCase("volunteer@foodbridge.org")) {
                User volunteerUser = new User(
                    "Arjun Volunteer",
                    "volunteer@foodbridge.org",
                    passwordEncoder.encode("password123"),
                    UserRole.VOLUNTEER,
                    null,
                    now
                );
                userRepository.save(volunteerUser);
            }
        };
    }
}
