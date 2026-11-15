package com.musfar.talep.service;

import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Oturum;
import com.musfar.talep.repo.KullaniciRepository;
import com.musfar.talep.repo.OturumRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Component
public class OturumFiltresi extends OncePerRequestFilter {

    public static final String KULLANICI_ATTR = "musfar.kullanici";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OturumRepository oturumlar;
    private final KullaniciRepository kullanicilar;

    public OturumFiltresi(OturumRepository oturumlar, KullaniciRepository kullanicilar) {
        this.oturumlar = oturumlar;
        this.kullanicilar = kullanicilar;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7).trim();
            if (!token.isEmpty()) {
                String hash = sha256Hex(token);
                Optional<Oturum> oturum = oturumlar.findByTokenHashAndIptalFalse(hash);
                if (oturum.isPresent()) {
                    Oturum o = oturum.get();
                    if (o.getSonKullanma().isAfter(Instant.now())) {
                        Kullanici k = kullanicilar.findById(o.getKullanici().getId()).orElse(null);
                        if (k != null && k.isAktif() && k.isEmailDogrulandi()) {
                            request.setAttribute(KULLANICI_ATTR, k);
                        }
                    }
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    public static String uretToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Optional<Kullanici> mevcutKullanici(HttpServletRequest request) {
        Object o = request.getAttribute(KULLANICI_ATTR);
        return o instanceof Kullanici ? Optional.of((Kullanici) o) : Optional.empty();
    }
}
