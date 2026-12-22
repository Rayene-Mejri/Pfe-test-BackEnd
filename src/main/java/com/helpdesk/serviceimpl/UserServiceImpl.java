package com.helpdesk.serviceimpl;

import com.helpdesk.config.SortRules;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.user.UserCreateRequest;
import com.helpdesk.dto.user.UserFilter;
import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.dto.user.UserUpdateRequest;
import com.helpdesk.entities.User;
import com.helpdesk.enums.Role;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.mappers.UserMapper;
import com.helpdesk.repositories.SearchPatterns;
import com.helpdesk.repositories.UserRepository;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.UserService;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final Set<String> SORTS = Set.of("lastName", "email", "role", "department", "createdAt");

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final UserMapper userMapper;

    @Override
    public PageResponse<UserResponse> search(UserFilter filter, Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (filter.q() != null && !filter.q().isBlank()) {
                String like = SearchPatterns.contains(filter.q());
                Expression<String> fullName = cb.concat(cb.concat(root.get("firstName"), " "), root.get("lastName"));
                where.add(cb.or(cb.like(cb.lower(fullName), like, SearchPatterns.ESCAPE),
                        cb.like(root.get("email"), like, SearchPatterns.ESCAPE),
                        cb.like(cb.lower(root.get("department")), like, SearchPatterns.ESCAPE)));
            }
            if (filter.role() != null) {
                where.add(cb.equal(root.get("role"), filter.role()));
            }
            if (filter.enabled() != null) {
                where.add(cb.equal(root.get("enabled"), filter.enabled()));
            }
            if (filter.technicianRequested() != null) {
                where.add(cb.equal(root.get("technicianRequested"), filter.technicianRequested()));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        return PageResponse.of(userRepository.findAll(spec, SortRules.check(pageable, SORTS)), userMapper::toResponse);
    }

    @Override
    public List<UserSummary> options() {
        return userRepository.findByEnabledTrueOrderByLastNameAscFirstNameAsc().stream().map(userMapper::toSummary).toList();
    }

    @Override
    public UserResponse get(Long id) {
        return userMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest r) {
        String email = normalize(r.email());
        requireFreeEmail(email);
        User user = new User();
        apply(user, r.firstName(), r.lastName(), email, r.phone(), r.department(), r.role());
        user.setPasswordHash(passwordHasher.hash(r.password()));
        return userMapper.toResponse(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UserUpdateRequest r, AuthenticatedUser actor) {
        User user = find(id);
        // Un admin ne peut ni se désactiver ni se rétrograder : il en reste donc toujours au moins un.
        if (id.equals(actor.id()) && (!r.enabled() || r.role() != user.getRole())) {
            throw new ConflictException("You cannot disable your own account or change your own role");
        }
        String email = normalize(r.email());
        if (!email.equals(user.getEmail())) {
            requireFreeEmail(email);
        }
        apply(user, r.firstName(), r.lastName(), email, r.phone(), r.department(), r.role());
        user.setEnabled(r.enabled());
        // Enregistrer la fiche vaut décision : le rôle choisi par l'admin accepte ou refuse la demande.
        user.setTechnicianRequested(false);
        if (r.password() != null && !r.password().isBlank()) {
            user.setPasswordHash(passwordHasher.hash(r.password()));
            user.setTokenVersion(user.getTokenVersion() + 1);
        }
        return userMapper.toResponse(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional
    public void delete(Long id, AuthenticatedUser actor) {
        if (id.equals(actor.id())) {
            throw new ConflictException("You cannot delete your own account");
        }
        User user = find(id);
        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This account is linked to tickets or equipment: disable it instead of deleting it");
        }
    }

    private void apply(User user, String firstName, String lastName, String email, String phone, String department, Role role) {
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setEmail(email);
        user.setPhone(Texts.blankToNull(phone));
        user.setDepartment(Texts.blankToNull(department));
        user.setRole(role);
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private void requireFreeEmail(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("This email address is already in use");
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
