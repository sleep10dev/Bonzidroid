package com.bonzibuddy.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PersonaTest {
    @Test public void cadaUmFalaDoSeuJeito() {
        assertEquals("Tchau! Eu sou o BonziBuddy.", Persona.voiced(0, "Tchau! Eu sou o BonziBuddy."));
        assertEquals("Tchau! Eu sou o Peedy.", Persona.voiced(1, "Tchau! Eu sou o BonziBuddy."));
        assertEquals("Eu levo a poção do Merlin no BonziWORLD", Persona.voiced(2, "Eu levo a banana do Bonzi no BonziWORLD"));
        assertEquals(Phrases.FACTS[0], Persona.voiced(1, Phrases.FACTS[0]));
    }
}
