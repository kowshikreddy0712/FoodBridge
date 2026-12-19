package com.foodbridge.common.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListing;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.organization.Organization;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;

@Configuration
@Profile("dev")
public class DataInitializer {

    @Bean
    @Order(1)
    CommandLineRunner initDemoData(
        UserRepository userRepository,
        OrganizationRepository organizationRepository,
        FoodListingRepository foodListingRepository,
        PasswordEncoder passwordEncoder,
        Clock clock
    ) {
        return args -> {
            Instant now = clock.instant();

            // 1. Admin User
            if (!userRepository.existsByEmailIgnoreCase("admin@foodbridge.org")) {
                User adminUser = new User(
                    "Admin System",
                    "admin@foodbridge.org",
                    passwordEncoder.encode("password123"),
                    UserRole.ADMIN,
                    null,
                    now
                );
                userRepository.save(adminUser);
            }

            // 2. Donor Organizations & Users
            var donorOrgsData = List.of(
                new OrgSeed("Apex Supermarket & Caterers", "Vijayawada Central", "contact@apexsurplus.org", "https://images.unsplash.com/photo-1578916171728-46686eac8d58?auto=format&fit=crop&w=800&q=80", "Ravi Donor", "donor@foodbridge.org"),
                new OrgSeed("Grand Hotel & Banquets", "Visakhapatnam MVP", "events@grandhotelvizag.org", "https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=800&q=80", "Kiran Hotelier", "donor2@foodbridge.org"),
                new OrgSeed("Sri Krishna Bakery & Sweets", "Tirupati Town", "orders@krishnabakery.org", "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=800&q=80", "Suresh Baker", "donor3@foodbridge.org"),
                new OrgSeed("Andhra Fresh Agri Produce", "Guntur Urban", "supply@andhrafresh.org", "https://images.unsplash.com/photo-1540420773420-3366772f4999?auto=format&fit=crop&w=800&q=80", "Venkat Farmer", "donor4@foodbridge.org"),
                new OrgSeed("Coastal Catering Services", "Kakinada Port", "info@coastalcatering.org", "https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=800&q=80", "Anand Cook", "donor5@foodbridge.org")
            );

            for (var d : donorOrgsData) {
                if (!userRepository.existsByEmailIgnoreCase(d.email)) {
                    Organization org = new Organization(
                        d.name,
                        OrganizationType.DONOR_ORG,
                        d.district,
                        d.contactEmail,
                        d.imageUrl,
                        now
                    );
                    org.updateVerification(VerificationStatus.APPROVED, now);
                    org = organizationRepository.save(org);

                    User user = new User(
                        d.userName,
                        d.email,
                        passwordEncoder.encode("password123"),
                        UserRole.DONOR,
                        org.getId(),
                        now
                    );
                    userRepository.save(user);
                }
            }

            // 3. Recipient Organizations & Users
            var recipientOrgsData = List.of(
                new OrgSeed("Hope Community Kitchen NGO", "Visakhapatnam MVP", "help@hopekitchengo.org", "https://images.unsplash.com/photo-1593113598332-cd288d649433?auto=format&fit=crop&w=800&q=80", "Priya Recipient", "recipient@foodbridge.org"),
                new OrgSeed("Sneha Old Age Home & Care", "Vijayawada Central", "care@snehaoldage.org", "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?auto=format&fit=crop&w=800&q=80", "Lakshmi Care", "recipient2@foodbridge.org"),
                new OrgSeed("Jyothi Childrens Orphanage", "Tirupati Town", "support@jyothiorphanage.org", "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?auto=format&fit=crop&w=800&q=80", "Ramesh Director", "recipient3@foodbridge.org"),
                new OrgSeed("Navjeevan Shelter Home", "Guntur Urban", "help@navjeevanshelter.org", "https://images.unsplash.com/photo-1593113598332-cd288d649433?auto=format&fit=crop&w=800&q=80", "Sunitha Worker", "recipient4@foodbridge.org")
            );

            for (var r : recipientOrgsData) {
                if (!userRepository.existsByEmailIgnoreCase(r.email)) {
                    Organization org = new Organization(
                        r.name,
                        OrganizationType.RECIPIENT_ORG,
                        r.district,
                        r.contactEmail,
                        r.imageUrl,
                        now
                    );
                    org.updateVerification(VerificationStatus.APPROVED, now);
                    org = organizationRepository.save(org);

                    User user = new User(
                        r.userName,
                        r.email,
                        passwordEncoder.encode("password123"),
                        UserRole.RECIPIENT,
                        org.getId(),
                        now
                    );
                    userRepository.save(user);
                }
            }

            // 4. Volunteer User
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

            // 5. Rich Food Listings
            var donorOrgList = organizationRepository.findAll().stream()
                .filter(o -> o.getType() == OrganizationType.DONOR_ORG)
                .toList();

            if (!donorOrgList.isEmpty() && foodListingRepository.count() == 0) {
                var listingsData = List.of(
                    new ListingSeed(0, "Hyderabadi Dum Biryani Packs", "Prepared Hot Meals", new BigDecimal("120.0"), FoodUnit.PORTION, 2, "Packed in insulated foil containers, hot and fresh.", AllergenStatus.DECLARED, "Dairy, Nuts", "Benz Circle", "Vijayawada", "MG Road Near Signal 3", "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(0, "Fresh Assorted Bakery Bread & Buns", "Bakery & Pastry", new BigDecimal("85.0"), FoodUnit.KG, 12, "Baked this morning, kept in sanitized crates.", AllergenStatus.DECLARED, "Gluten, Wheat", "Governorpet", "Vijayawada", "Eluru Road Market", "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(1, "Vegetable Thali Meals Boxes", "Prepared Hot Meals", new BigDecimal("150.0"), FoodUnit.PORTION, 4, "Rice, Dal, Sambar, Curry, and Chapati.", AllergenStatus.NONE_DECLARED, "", "MVP Colony", "Visakhapatnam", "Beach Road Junction", "https://images.unsplash.com/photo-1626777552726-4a6b54c97e46?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(1, "Fresh Farm Tomatoes & Carrots", "Fresh Produce", new BigDecimal("250.0"), FoodUnit.KG, 24, "Grade-A farm fresh vegetables.", AllergenStatus.NONE_DECLARED, "", "NAD Kotha Road", "Visakhapatnam", "Rythu Bazaar Stall 12", "https://images.unsplash.com/photo-1540420773420-3366772f4999?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(2, "Milk Packets & Fresh Curd", "Dairy & Beverages", new BigDecimal("300.0"), FoodUnit.L, 18, "Refrigerated dairy cartons, pasteurized.", AllergenStatus.DECLARED, "Dairy", "Leela Circle", "Tirupati", "Main Dairy Depot", "https://images.unsplash.com/photo-1550583724-b2692b85b150?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(2, "Sweet Mysore Pak & Ladoos", "Bakery & Pastry", new BigDecimal("50.0"), FoodUnit.KG, 36, "Hygienically boxed traditional sweets.", AllergenStatus.DECLARED, "Ghee, Nuts", "Car Street", "Tirupati", "Temple View Street", "https://images.unsplash.com/photo-1599785209707-a456fc1337bb?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(3, "Organic Sona Masuri Rice Bags", "Grains & Staples", new BigDecimal("500.0"), FoodUnit.KG, 168, "Dry stored in moisture-proof bags.", AllergenStatus.NONE_DECLARED, "", "Arundelpet", "Guntur", "Wholesale Grain Market", "https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(3, "Fresh Mixed Fruit Baskets", "Fresh Produce", new BigDecimal("90.0"), FoodUnit.KG, 20, "Apples, Bananas, Pomegranates sorted.", AllergenStatus.NONE_DECLARED, "", "Brodipet", "Guntur", "Central Market", "https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=800&q=80"),
                    new ListingSeed(4, "Coastal Fish Curry & Steamed Rice", "Prepared Hot Meals", new BigDecimal("100.0"), FoodUnit.PORTION, 5, "Prepared in stainless steel containers.", AllergenStatus.DECLARED, "Fish", "Port Area", "Kakinada", "Fishing Harbour Road", "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=800&q=80")
                );

                var firstDonorUser = userRepository.findAll().stream()
                    .filter(u -> u.getRole() == UserRole.DONOR)
                    .findFirst()
                    .orElse(null);

                if (firstDonorUser != null) {
                    for (var l : listingsData) {
                        var donorOrg = donorOrgList.get(l.orgIndex % donorOrgList.size());
                        FoodListing listing = new FoodListing(
                            donorOrg.getId(),
                            firstDonorUser.getId(),
                            l.title,
                            l.category,
                            l.quantity,
                            l.unit,
                            now.minus(2, ChronoUnit.HOURS),
                            now.plus(l.expiryHoursInFuture, ChronoUnit.HOURS),
                    l.storageNotes,
                            l.allergenStatus,
                            l.allergens,
                            l.pickupArea,
                            l.pickupDistrict,
                            l.pickupAddress,
                            l.imageUrl,
                            true,
                            now
                        );
                        listing.publish(true, now);
                        foodListingRepository.save(listing);
                    }
                }
            }
        };
    }

    private record OrgSeed(String name, String district, String contactEmail, String imageUrl, String userName, String email) {}
    private record ListingSeed(int orgIndex, String title, String category, BigDecimal quantity, FoodUnit unit, int expiryHoursInFuture, String storageNotes, AllergenStatus allergenStatus, String allergens, String pickupArea, String pickupDistrict, String pickupAddress, String imageUrl) {}
}
