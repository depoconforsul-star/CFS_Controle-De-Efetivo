package com.cfs.sistema;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import jakarta.mail.internet.MimeMessage;
import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*") // Permite que o Tampermonkey envie dados mesmo estando no site do Webdutos
public class CsvController {

    // --- CONFIGURAÇÃO DO GMAIL GESTOR ---
    private final String GMAIL_GESTOR = "seu_email_gestor@gmail.com";
    private final String SENHA_DE_APP = "xxxx xxxx xxxx xxxx"; // Suas 16 letras geradas no Google

    // 1. ENDPOINT QUE RECEBE O BACKUP DO TAMPERMONKEY E SALVA EM PASTAS POR DATA
    @PostMapping("/csv/upload")
    public String salvarBackupCSV(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return "Arquivo vazio.";

        try {
            // Cria a árvore de subpastas de forma instantânea: CFS_CSV/Ano-Mês-Dia/
            String dataHoje = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String caminhoDiretorio = "CFS_CSV/" + dataHoje;
            
            File diretorio = new File(caminhoDiretorio);
            if (!diretorio.exists()) {
                diretorio.mkdirs(); 
            }

            // Salva o arquivo fisicamente na pasta cronológica
            File arquivoDestino = new File(caminhoDiretorio + "/" + file.getOriginalFilename());
            try (BufferedOutputStream stream = new BufferedOutputStream(new FileOutputStream(arquivoDestino))) {
                stream.write(file.getBytes());
            }

            System.out.println("✅ Backup salvo com sucesso em: " + arquivoDestino.getAbsolutePath());
            return "Backup realizado com sucesso!";

        } catch (IOException e) {
            e.printStackTrace();
            return "Erro ao salvar arquivo: " + e.getMessage();
        }
    }

    // 2. ENDPOINT DE CADASTRO QUE DISPARA E-MAIL DE VALIDAÇÃO NATIVO
    @PostMapping("/cadastro")
    public String dispararEmailCadastro(@RequestParam String email, @RequestParam String senha) {
        
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost("https://gmail.com");
        mailSender.setPort(587);
        mailSender.setUsername(GMAIL_GESTOR);
        mailSender.setPassword(SENHA_DE_APP);

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");
            
            helper.setFrom(GMAIL_GESTOR);
            helper.setTo(email);
            helper.setSubject("CFS - Ativação de Cadastro");
            
            String linkValidacao = "http://localhost:8080/dados_mestre.html"; 
            String htmlBody = "<h3>Cadastro Recebido com Sucesso!</h3>"
                            + "<p>Seus dados foram registrados no Sistema CFS.</p>"
                            + "<p>Para ativar sua conta e acessar as ferramentas, clique abaixo:</p>"
                            + "<a href='" + linkValidacao + "' style='background:#2563eb;color:white;padding:10px 15px;text-decoration:none;border-radius:4px;display:inline-block;'>Validar Meu Acesso</a>";
            
            helper.setText(htmlBody, true);
            mailSender.send(mimeMessage);
            
            System.out.println("✉️ E-mail enviado nativamente para: " + email);
            return "Cadastro pré-realizado! Link de validação enviado para o e-mail.";
            
        } catch (Exception e) {
            e.printStackTrace();
            return "Erro ao disparar e-mail: " + e.getMessage();
        }
    }
}
