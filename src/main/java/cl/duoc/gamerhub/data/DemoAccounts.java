package cl.duoc.gamerhub.data;

import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.service.AccountService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.core.env.Environment;
@Component
public class DemoAccounts implements CommandLineRunner {
    private final AccountService service; private final AccountRepository accounts; private final Environment env;
    public DemoAccounts(AccountService service,AccountRepository accounts,Environment env){this.service=service;this.accounts=accounts;this.env=env;}
    public void run(String... args){
        String password=env.getProperty("DEMO_PASSWORD");
        if(password==null)return;
        if(password.length()<10||password.length()>60||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("DEMO_PASSWORD debe tener entre 10 y 60 caracteres y hasta 72 bytes UTF-8.");
        for(String name:java.util.List.of("player1","player2","player3")){
            String email=name+"@gamerhub.test";
            if(!accounts.existsByEmail(email))service.register(name,email,password);
        }
    }
}
