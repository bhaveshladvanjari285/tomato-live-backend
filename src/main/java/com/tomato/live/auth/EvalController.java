package com.tomato.live.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/eval")
public class EvalController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public EvalController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/actors")
    public Map<String, Object> seedActors() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);

        UserEntity customer = createActor("customer-" + suffix + "@tomato.live", "Eval Customer", Role.CUSTOMER);
        UserEntity restaurant = createActor("restaurant-" + suffix + "@tomato.live", "Eval Restaurant", Role.RESTAURANT);
        UserEntity rider = createActor("rider-" + suffix + "@tomato.live", "Eval Rider", Role.RIDER);

        return Map.of(
                "customer", Map.of("id", customer.getId(), "token", jwtService.generateToken(customer)),
                "restaurant", Map.of("id", restaurant.getId(), "token", jwtService.generateToken(restaurant)),
                "rider", Map.of("id", rider.getId(), "token", jwtService.generateToken(rider))
        );
    }

    private UserEntity createActor(String email, String name, Role role) {
        UserEntity user = new UserEntity(email, passwordEncoder.encode("EvalPass@123"), name, role);
        return userRepository.save(user);
    }
}