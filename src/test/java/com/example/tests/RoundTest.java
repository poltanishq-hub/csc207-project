package com.example.tests;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.gameround.Round;
import org.junit.jupiter.api.Test;

class RoundTest {

  @Test
  void zeroRoundsShouldBeRejected() {

    assertThrows(IllegalArgumentException.class, () -> Round.runRounds(0));
  }

  @Test
  void fourRoundsShouldBeRejected() {

    assertThrows(IllegalArgumentException.class, () -> Round.runRounds(4));
  }

  @Test
  void sixRoundsShouldBeRejected() {

    assertThrows(IllegalArgumentException.class, () -> Round.runRounds(6));
  }

  @Test
  void negativeRoundsShouldBeRejected() {

    assertThrows(IllegalArgumentException.class, () -> Round.runRounds(-1));
  }
}
