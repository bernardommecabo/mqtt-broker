package org.bernardomecabo.broker.handlers;

import java.io.ByteArrayInputStream;
import java.security.KeyStore;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

public class CertificateValidator {

    private final PublicKey caPublicKey;

    public CertificateValidator(String brokerKeystorePath, String keystorePassword, String alias) {
        try {
            KeyStore ks = KeyStore.getInstance("JKS");
            try (var stream = CertificateValidator.class.getClassLoader().getResourceAsStream(brokerKeystorePath)) {
                if (stream == null) throw new RuntimeException("Arquivo não encontrado no classpath: " + brokerKeystorePath);
                ks.load(stream, keystorePassword.toCharArray());
            }
            this.caPublicKey = ks.getCertificate(alias).getPublicKey();
            System.out.println("[BROKER] CA carregada. Pronto para autenticar clientes.");
        } catch (Exception e) {
            throw new RuntimeException("Erro ao carregar keystore do broker: " + e.getMessage(), e);
        }
    }

    public boolean validate(byte[] certBytes) {
        try {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            X509Certificate clientCert = (X509Certificate) cf.generateCertificate(
                    new ByteArrayInputStream(certBytes)
            );
            clientCert.verify(caPublicKey);
            clientCert.checkValidity();

            System.out.println("[BROKER] Certificado válido para: " + clientCert.getSubjectX500Principal().getName());
            return true;

        } catch (Exception e) {
            System.out.println("[BROKER] Certificado INVÁLIDO: " + e.getMessage());
            return false;
        }
    }
}
