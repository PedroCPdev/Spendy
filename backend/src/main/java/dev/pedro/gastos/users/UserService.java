package dev.pedro.gastos.users;

import dev.pedro.gastos.shared.NotFoundException;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public User get(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
    }

    @Transactional
    public User updateSalary(UUID id, BigDecimal salary) {
        var user = get(id);
        user.setSalary(salary);
        return user;
    }
}
