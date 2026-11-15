package br.com.jose.persistence.repositories.memory;

import br.com.jose.persistence.repositories.UserRepository;
import br.com.jose.shared.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryUserRepository implements UserRepository {

    // ATENÇÃO: HashMap NÃO é thread-safe.
    private final Map<UUID, User> byId = new HashMap<>();
    private final Map<String, User> byUsername = new HashMap<>();

    @Override
    public User save(User user) {
        byId.put(user.getId(), user);
        byUsername.put(user.getUsername(), user);
        return user;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(byUsername.get(username));
    }

    @Override
    public List<User> findAll() {
        return new ArrayList<>(byId.values());
    }
}
