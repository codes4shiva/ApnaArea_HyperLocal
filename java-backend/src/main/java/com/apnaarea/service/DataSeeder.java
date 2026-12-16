package com.apnaarea.service;

import com.apnaarea.domain.*;
import com.apnaarea.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/**
 * Idempotent demo data seeder for local/dev environments only.
 * Active only when isDemo=true in application-local.yml or via @ConditionalOnProperty.
 * Uses existence checks to prevent duplicate data on application restarts.
 */
import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@Profile("local")
@RequiredArgsConstructor
public class DataSeeder {

    private final UserRepository userRepository;
    private final NeighborhoodRepository neighborhoodRepository;
    private final MembershipRepository membershipRepository;
    private final PostRepository postRepository;
    private final PincodeRepository pincodeRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Triggered on application startup. Idempotent—checks existence before creating each record.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedDemoData() {
        log.info("DataSeeder: Starting idempotent demo data seeding...");

        seedPincodes();
        seedUsers();
        seedNeighborhoods();
        seedMemberships();
        seedPosts();

        log.info("DataSeeder: Demo data seeding completed successfully.");
    }

    /**
     * Seed sample Indian pincodes with valid areas, districts, and states.
     */
    private void seedPincodes() {
        List<Pincode> pincodes = Arrays.asList(
            Pincode.builder()
                .pincode("560038")
                .area("Whitefield")
                .district("Bengaluru")
                .state("Karnataka")
                .lat(new BigDecimal("12.969124"))
                .lon(new BigDecimal("77.717385"))
                .build(),
            Pincode.builder()
                .pincode("110016")
                .area("Defence Colony")
                .district("New Delhi")
                .state("Delhi")
                .lat(new BigDecimal("28.5681"))
                .lon(new BigDecimal("77.2345"))
                .build(),
            Pincode.builder()
                .pincode("400005")
                .area("Fort")
                .district("Mumbai")
                .state("Maharashtra")
                .lat(new BigDecimal("18.9596"))
                .lon(new BigDecimal("72.8295"))
                .build(),
            Pincode.builder()
                .pincode("700001")
                .area("Esplanade")
                .district("Kolkata")
                .state("West Bengal")
                .lat(new BigDecimal("22.5726"))
                .lon(new BigDecimal("88.3639"))
                .build(),
            Pincode.builder()
                .pincode("560001")
                .area("Vidhana Soudha")
                .district("Bengaluru")
                .state("Karnataka")
                .lat(new BigDecimal("12.9816"))
                .lon(new BigDecimal("77.5906"))
                .build(),
            Pincode.builder()
                .pincode("321608")
                .area("Vivekanand Colony")
                .district("Dholpur")
                .state("Rajasthan")
                .lat(new BigDecimal("26.0565"))
                .lon(new BigDecimal("77.8975"))
                .build()
        );

        for (Pincode pincode : pincodes) {
            if (!pincodeRepository.existsByPincode(pincode.getPincode())) {
                pincodeRepository.save(pincode);
            }
        }
        log.info("DataSeeder: Pincodes seeded.");
    }

    /**
     * Seed demo users with realistic names and deterministic avatar URLs.
     */
    private void seedUsers() {
        List<User> users = Arrays.asList(
            User.builder()
                .name("Priya Sharma")
                .email("priya.sharma@example.com")
                .passwordHash(passwordEncoder.encode("TestPassword123"))
                .emailVerified(true)
                .isDemo(true)
                .role(UserRole.USER)
                .avatarUrl("https://api.dicebear.com/7.x/avataaars/svg?seed=PriyaSharma")
                .bio("Tech enthusiast and community advocate in Bengaluru")
                .build(),
            User.builder()
                .name("Rajesh Kumar")
                .email("rajesh.kumar@example.com")
                .passwordHash(passwordEncoder.encode("TestPassword123"))
                .emailVerified(true)
                .isDemo(true)
                .role(UserRole.USER)
                .avatarUrl("https://api.dicebear.com/7.x/avataaars/svg?seed=RajeshKumar")
                .bio("Local entrepreneur, always helping neighbors")
                .build(),
            User.builder()
                .name("Anjali Patel")
                .email("anjali.patel@example.com")
                .passwordHash(passwordEncoder.encode("TestPassword123"))
                .emailVerified(true)
                .isDemo(true)
                .role(UserRole.USER)
                .avatarUrl("https://api.dicebear.com/7.x/avataaars/svg?seed=AnjaliPatel")
                .bio("Yoga instructor and wellness coach")
                .build(),
            User.builder()
                .name("Vikas Desai")
                .email("vikas.desai@example.com")
                .passwordHash(passwordEncoder.encode("TestPassword123"))
                .emailVerified(true)
                .isDemo(true)
                .role(UserRole.USER)
                .avatarUrl("https://api.dicebear.com/7.x/avataaars/svg?seed=VikaDesai")
                .bio("Software developer and open-source contributor")
                .build(),
            User.builder()
                .name("Deepa Nair")
                .email("deepa.nair@example.com")
                .passwordHash(passwordEncoder.encode("TestPassword123"))
                .emailVerified(true)
                .isDemo(true)
                .role(UserRole.USER)
                .avatarUrl("https://api.dicebear.com/7.x/avataaars/svg?seed=DeepaNair")
                .bio("Food blogger and community organizer")
                .build()
        );

        for (User user : users) {
            if (!userRepository.existsByEmail(user.getEmail())) {
                userRepository.save(user);
            }
        }
        log.info("DataSeeder: Users seeded.");
    }

    /**
     * Seed demo neighborhoods with realistic Indian localities and valid pincodes.
     */
    private void seedNeighborhoods() {
        List<User> users = userRepository.findAll();
        if (users.isEmpty()) return;

        User creator1 = users.get(0); // Priya
        User creator2 = users.get(1); // Rajesh

        List<Neighborhood> neighborhoods = Arrays.asList(
            Neighborhood.builder()
                .name("Whitefield Tech Hub")
                .description("Modern residential area with IT companies and startups")
                .pincode("560038")
                .createdBy(creator1.getId())
                .isDemo(true)
                .build(),
            Neighborhood.builder()
                .name("Defence Colony Residents")
                .description("Established neighborhood with amenities and green spaces")
                .pincode("110016")
                .createdBy(creator2.getId())
                .isDemo(true)
                .build(),
            Neighborhood.builder()
                .name("Fort South Mumbai")
                .description("Heritage area with historic buildings and bustling community")
                .pincode("400005")
                .createdBy(creator1.getId())
                .isDemo(true)
                .build(),
            Neighborhood.builder()
                .name("Vivekanand Colony")
                .description("Vibrant community in Dholpur, Rajasthan with local markets and cultural heritage")
                .pincode("321608")
                .createdBy(creator2.getId())
                .isDemo(true)
                .build()
        );

        for (Neighborhood nb : neighborhoods) {
            if (!neighborhoodRepository.existsByNameAndPincode(nb.getName(), nb.getPincode())) {
                neighborhoodRepository.save(nb);
            }
        }
        log.info("DataSeeder: Neighborhoods seeded.");
    }

    /**
     * Seed memberships—add users to neighborhoods as residents or moderators.
     */
    private void seedMemberships() {
        List<User> users = userRepository.findAll();
        List<Neighborhood> neighborhoods = neighborhoodRepository.findAll();

        if (users.isEmpty() || neighborhoods.isEmpty()) return;

        // Creator is moderator, others are residents
        for (Neighborhood nb : neighborhoods) {
            User creator = users.stream()
                .filter(u -> u.getId().equals(nb.getCreatedBy()))
                .findFirst()
                .orElse(null);

            if (creator != null) {
                // Add creator as moderator
                if (!membershipRepository.existsByUserIdAndNeighborhoodId(creator.getId(), nb.getId())) {
                    membershipRepository.save(Membership.builder()
                        .user(creator)
                        .neighborhood(nb)
                        .role(MembershipRole.MODERATOR)
                        .build());
                }
            }

            // Add other users as residents
            for (User user : users) {
                if (!user.getId().equals(nb.getCreatedBy())) {
                    if (!membershipRepository.existsByUserIdAndNeighborhoodId(user.getId(), nb.getId())) {
                        membershipRepository.save(Membership.builder()
                            .user(user)
                            .neighborhood(nb)
                            .role(MembershipRole.RESIDENT)
                            .build());
                    }
                }
            }
        }
        log.info("DataSeeder: Memberships seeded.");
    }

    /**
     * Seed demo posts in neighborhoods with community conversations.
     */
    private void seedPosts() {
        List<User> users = userRepository.findAll();
        List<Neighborhood> neighborhoods = neighborhoodRepository.findAll();

        if (users.isEmpty() || neighborhoods.isEmpty()) return;

        List<Post> posts = Arrays.asList(
            Post.builder()
                .neighborhood(neighborhoods.get(0))
                .user(users.get(0)) // Priya
                .text("Welcome to Whitefield! 🎉 Excited to build our community here. Let's organize weekly meetups and support local businesses together!")
                .imageUrl(null)
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(0))
                .user(users.get(1)) // Rajesh
                .text("Has anyone noticed the new café that just opened on White Plaza Road? Great coffee and ambiance. Highly recommend! ☕")
                .imageUrl("https://picsum.photos/seed/whitefield-cafe/600/400")
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(0))
                .user(users.get(2)) // Anjali
                .text("Yoga sessions every Sunday at 7 AM in the community park. Free for all neighbors! Join us for health and wellness. 🧘‍♀️")
                .imageUrl(null)
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(1))
                .user(users.get(1)) // Rajesh
                .text("Defence Colony Heritage Walk this Saturday! Learn about the colonial architecture and local history. Meet at the main gate at 9 AM.")
                .imageUrl("https://picsum.photos/seed/heritage-walk/600/400")
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(1))
                .user(users.get(3)) // Vikas
                .text("Setting up a coding mentorship group for students in the neighborhood. Interested? Drop a reply below!")
                .imageUrl(null)
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(2))
                .user(users.get(4)) // Deepa
                .text("New food festival coming to Fort next month! Local restaurants showcasing their specialties. Mark your calendars! 🍜")
                .imageUrl("https://picsum.photos/seed/food-festival/600/400")
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(3))
                .user(users.get(0)) // Priya
                .text("Welcome to Vivekanand Colony! Happy to see our neighborhood growing. Let's keep our streets clean and support each other. 🤝")
                .imageUrl(null)
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(3))
                .user(users.get(1)) // Rajesh
                .text("Great news! The local market is organizing a weekly farmers' market every Thursday. Fresh produce at affordable prices! 🥕🍅")
                .imageUrl("https://picsum.photos/seed/farmers-market/600/400")
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(3))
                .user(users.get(2)) // Anjali
                .text("Looking for neighbors interested in a weekly badminton group at the community center. Any takers? Let me know! 🏸")
                .imageUrl(null)
                .isHidden(false)
                .reportsCount(0)
                .build(),
            Post.builder()
                .neighborhood(neighborhoods.get(3))
                .user(users.get(3)) // Vikas
                .text("Has anyone faced water supply issues in the last few days? Please report to the municipal office. I can help with the complaint number if needed. 💧")
                .imageUrl(null)
                .isHidden(false)
                .reportsCount(0)
                .build()
        );

        for (Post post : posts) {
            // Check if similar post doesn't exist (by user, neighborhood, and text preview)
            List<Post> existing = postRepository.findByUserIdAndNeighborhoodId(post.getUser().getId(), post.getNeighborhood().getId());
            boolean isDuplicate = existing.stream()
                .anyMatch(p -> p.getText().substring(0, Math.min(50, p.getText().length()))
                    .equals(post.getText().substring(0, Math.min(50, post.getText().length()))));

            if (!isDuplicate) {
                postRepository.save(post);
            }
        }
        log.info("DataSeeder: Posts seeded.");
    }
}
