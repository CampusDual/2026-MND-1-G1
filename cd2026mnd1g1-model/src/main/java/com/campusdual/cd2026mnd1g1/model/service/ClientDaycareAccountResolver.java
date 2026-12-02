package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ClientGroomingAccountNotConfiguredException;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resuelve la guardería cliente vinculada a la identidad autenticada.
 */
@Service
@Transactional(readOnly = true)
public class ClientDaycareAccountResolver {

    private static final String ACCOUNT_NOT_CONFIGURED =
            "La cuenta no está vinculada a una guardería cliente activa";

    private final UserRepository userRepository;

    public ClientDaycareAccountResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Valida la identidad y devuelve su cuenta de guardería cliente activa.
     *
     * @param username identidad autenticada
     * @return usuario vinculado al centro cliente
     */
    public UserEntity findAuthenticatedClient(String username) {
        if (username == null || username.isBlank()) {
            throw new ClientGroomingAccountNotConfiguredException(ACCOUNT_NOT_CONFIGURED);
        }
        UserEntity user = this.userRepository.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new ClientGroomingAccountNotConfiguredException(ACCOUNT_NOT_CONFIGURED));
        if (!Boolean.TRUE.equals(user.getActive())
                || user.getCenter() == null
                || user.getRole() == null
                || !"TUTOR".equals(user.getRole().getName())
                || user.getCenter().getType() != CenterType.CLIENTE
                || !Boolean.TRUE.equals(user.getCenter().getActive())) {
            throw new ClientGroomingAccountNotConfiguredException(ACCOUNT_NOT_CONFIGURED);
        }
        return user;
    }
}
