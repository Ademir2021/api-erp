package br.com.centroinfo.api.controllers.authenticationcontroller;

import br.com.centroinfo.api.dtos.userDTO.AuthenticationDTO;
import br.com.centroinfo.api.dtos.userDTO.LoginResponseDTO;
import br.com.centroinfo.api.dtos.userDTO.RegisterDTO;
import br.com.centroinfo.api.dtos.userDTO.UpdateUserDTO;
import br.com.centroinfo.api.entities.users.User;
import br.com.centroinfo.api.providers.security.TokenService;
import br.com.centroinfo.api.repository.UserRepository;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("auth")

public class AuthenticationController {

    @Autowired
    private AuthenticationManager authenticationManager;
    @Autowired
    private UserRepository repository;
    @Autowired
    private TokenService tokenService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Validated AuthenticationDTO authenticationDTO) {
        var usernamePassword = new UsernamePasswordAuthenticationToken(authenticationDTO.login(),
                authenticationDTO.password());
        var auth = this.authenticationManager.authenticate(usernamePassword);
        User user = (User) auth.getPrincipal();
        var token = tokenService.generateToken(user);
        // Coletando todos os papéis
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());
        return ResponseEntity.ok(new LoginResponseDTO(user.getId(), token, user.getLogin(), roles));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Validated RegisterDTO authenticationDTO) {
        if (this.repository.findByLogin(authenticationDTO.login()) != null) {
            return ResponseEntity.badRequest().build();
        }
        String encryptedPassword = new BCryptPasswordEncoder()
                .encode(authenticationDTO.password());
        User newUser = new User(
                authenticationDTO.login(),
                encryptedPassword,
                authenticationDTO.role());
        this.repository.save(newUser);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/users")
    public List<User> list() {
        return repository.findAll();
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> update(
            @RequestBody @Validated UpdateUserDTO updateUserDTO,
            @PathVariable("id") Long id) {

        User user = this.repository.findById(id)
                .orElse(null);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        // Atualiza os campos
        user.setLogin(updateUserDTO.getLogin());
        if (updateUserDTO.getPassword() != null &&
                !updateUserDTO.getPassword().isBlank()) {
            String encryptedPassword = new BCryptPasswordEncoder()
                    .encode(updateUserDTO.getPassword());
            user.setPassword(encryptedPassword);
        }
        user.setRole(updateUserDTO.getRole());
        // Salva mantendo os demais campos, inclusive rules
        this.repository.save(user);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/register/{id}")
    public List<User> delete(@PathVariable("id") Long id) {
        this.repository.deleteById(id);
        return repository.findAll();
    }

}
