package com.portal.solicitacoes.auth_service.service;

import com.portal.solicitacoes.auth_service.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {
    public enum Resultado { ENVIADO, DESATIVADO, FALHA, SEM_DESTINATARIO }

    private final JavaMailSender mail;
    private final UsuarioRepository usuarios;

    @Value("${spring.mail.username}")
    private String remetente;
    @Value("${spring.mail.password}")
    private String senhaApp;
    @Value("${portal.url}")
    private String portal;

    public Resultado codigo(String email, String codigo) {
        return enviar(email, "PSI | Código de verificação", """
                Seu código de acesso ao Portal de Solicitações Internas é:

                %s

                Ele vale por 10 minutos e só pode ser usado uma vez.
                Não compartilhe este código. Se você não tentou entrar, avise o administrador.
                """.formatted(codigo));
    }

    public Resultado boasVindas(String email, String senha) {
        return enviar(email, "PSI | Sua conta foi criada", """
                Sua conta no Portal de Solicitações Internas está pronta.

                Login: %s
                Senha: %s

                Acesse o portal: %s

                Mantenha seus dados de acesso em sigilo. Se não reconhece este cadastro,
                entre em contato com o administrador do portal.
                """.formatted(email, senha, portal));
    }

    public Resultado resposta(Long usuarioId, Long pedidoId) {
        return usuarios.findById(usuarioId)
                .map(u -> enviar(u.getEmail(), "PSI | Nova resposta na solicitação #" + pedidoId, """
                        Há uma nova notificação sobre a solicitação #%d.
                        O operador registrou uma resposta.

                        Acesse %s e abra “Minhas solicitações” para consultar os detalhes.
                        """.formatted(pedidoId, portal)))
                .orElse(Resultado.SEM_DESTINATARIO);
    }

    private Resultado enviar(String destino, String assunto, String texto) {
        if (remetente.isBlank() || senhaApp.isBlank()) return Resultado.DESATIVADO;
        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(remetente);
        mensagem.setTo(destino);
        mensagem.setSubject(assunto);
        mensagem.setText(texto);
        try {
            mail.send(mensagem);
            return Resultado.ENVIADO;
        } catch (MailException ex) {
            // A exceção pode conter o corpo da mensagem com as credenciais.
            log.warn("Falha no envio de e-mail ({})", ex.getClass().getSimpleName());
            return Resultado.FALHA;
        }
    }
}
