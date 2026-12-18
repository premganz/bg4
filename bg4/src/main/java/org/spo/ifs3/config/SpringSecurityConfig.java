package org.spo.ifs3.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.spo.ifs.config.Bg4ProfileAuthenticationProvider;

@Configuration
@EnableWebSecurity
public class SpringSecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    public void configureGlobal(AuthenticationManagerBuilder auth)
            throws Exception {
        if (Bg4ProfileAuthenticationProvider.authenticationRequired()) {
            auth.authenticationProvider(
                    new Bg4ProfileAuthenticationProvider());
        }
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        if (Bg4ProfileAuthenticationProvider.authenticationRequired()) {
            http.authorizeRequests()
                    .anyRequest().authenticated()
                    .and()
                    .formLogin().permitAll()
                    .and()
                    .logout().permitAll();
        } else {
            http.authorizeRequests()
                    .anyRequest().permitAll();
        }
        http.csrf().disable();

    }

}
