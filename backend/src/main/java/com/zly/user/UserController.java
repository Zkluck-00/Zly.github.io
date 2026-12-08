package com.zly.user;

import com.zly.common.ApiException;
import com.zly.business.BusinessService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import static com.zly.business.BusinessRules.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {
    private final UserRepository users; private final PasswordEncoder encoder; private final BusinessService business;
    public UserController(UserRepository users, PasswordEncoder encoder,BusinessService business) { this.users = users; this.encoder = encoder;this.business=business; }
    @GetMapping public List<UserDtos.View> list() { return users.findAll().stream().filter(user -> !"ADMIN".equals(user.getRole())).map(UserDtos.View::from).toList(); }
    @Transactional @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserDtos.View createSeller(@Valid @RequestBody UserDtos.CreateSellerRequest request,@AuthenticationPrincipal UserAccount actor) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Ya existe una cuenta con ese correo.");
        UserAccount user = new UserAccount(); user.setName(request.name().trim()); user.setEmail(email); user.setPasswordHash(encoder.encode(request.password())); user.setRole(role(request.role())); user.setEnabled(true);
        users.saveAndFlush(user);business.audit(actor,"CREATE","USER",user.getId(),user.getRole());return UserDtos.View.from(user);
    }
    @Transactional @PutMapping("/{id}") public UserDtos.View updateSeller(@PathVariable Long id, @Valid @RequestBody UserDtos.UpdateSellerRequest request,@AuthenticationPrincipal UserAccount actor) {
        business.lockUser(id);UserAccount user = findSeller(id); String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCaseAndIdNot(email, id)) throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Ya existe una cuenta con ese correo.");
        boolean credentialsChanged = !user.getEmail().equalsIgnoreCase(email);
        user.setName(request.name().trim()); user.setEmail(email);
        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 10) throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_SHORT", "La nueva contraseña debe tener al menos 10 caracteres.");
            user.setPasswordHash(encoder.encode(request.password())); credentialsChanged = true;
        }
        if(request.role()!=null&&!role(request.role()).equals(user.getRole())){ensureClosed(user);user.setRole(role(request.role()));credentialsChanged=true;}
        if (credentialsChanged) user.setTokenVersion(user.getTokenVersion() + 1);
        users.saveAndFlush(user);business.audit(actor,"UPDATE","USER",id,user.getRole());return UserDtos.View.from(user);
    }
    @Transactional @PatchMapping("/{id}/enabled") public UserDtos.View setEnabled(@PathVariable Long id, @Valid @RequestBody UserDtos.EnabledRequest request,@AuthenticationPrincipal UserAccount actor) {
        business.lockUser(id);UserAccount user = findSeller(id);
        if(!request.enabled())ensureClosed(user);
        if (user.isEnabled() != request.enabled()) { user.setEnabled(request.enabled()); user.setTokenVersion(user.getTokenVersion() + 1); }
        users.saveAndFlush(user);business.audit(actor,"ACCESS","USER",id,request.enabled()?"Habilitado":"Deshabilitado");return UserDtos.View.from(user);
    }
    private String role(String role){if(role==null)return "SELLER";if(!List.of("SELLER","WAREHOUSE").contains(role))throw bad("Rol no válido.");return role;}
    private void ensureClosed(UserAccount user){if(business.cashCurrent(user).get("id")!=null)throw conflict("Cierra la caja del trabajador antes de modificar su acceso o rol.");}
    private UserAccount findSeller(Long id) {
        UserAccount user = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SELLER_NOT_FOUND", "No se encontró el vendedor."));
        if ("ADMIN".equals(user.getRole())) throw new ApiException(HttpStatus.NOT_FOUND, "SELLER_NOT_FOUND", "No se encontró el vendedor.");
        return user;
    }
}
