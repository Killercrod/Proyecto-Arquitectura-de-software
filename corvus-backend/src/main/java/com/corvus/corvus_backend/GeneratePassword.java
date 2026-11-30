
package com.corvus.corvus_backend;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Utilidad de desarrollo que imprime el hash BCrypt de una contraseña, para sembrar
 * un administrador en la base de datos. No forma parte de la API.
 */
public class GeneratePassword {

    /**
     * Imprime el hash.
     *
     * @param args no se usan
     */
    public static void main(String[] args) {

        BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

        String hash = encoder.encode("CorvusAdmin2026!");

        System.out.println("Password Hash:");
        System.out.println(hash);
    }
}

