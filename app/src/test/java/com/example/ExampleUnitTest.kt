package com.example

import com.example.ui.components.CalculatorEvaluator
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying financial calculator evaluator and basic logic.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun calculatorEvaluator_basicOperations() {
    // Addition
    assertEquals(70.0, CalculatorEvaluator.evaluate("50 + 20") ?: 0.0, 0.001)

    // Subtraction
    assertEquals(30.0, CalculatorEvaluator.evaluate("50 - 20") ?: 0.0, 0.001)

    // Multiplication
    assertEquals(100.0, CalculatorEvaluator.evaluate("25 × 4") ?: 0.0, 0.001)

    // Division
    assertEquals(25.0, CalculatorEvaluator.evaluate("100 ÷ 4") ?: 0.0, 0.001)
  }

  @Test
  fun calculatorEvaluator_operatorPrecedence() {
    // Multiplication before addition: 10 + (5 * 2) = 20
    assertEquals(20.0, CalculatorEvaluator.evaluate("10 + 5 × 2") ?: 0.0, 0.001)

    // Division before subtraction: 50 - (20 / 4) = 45
    assertEquals(45.0, CalculatorEvaluator.evaluate("50 - 20 ÷ 4") ?: 0.0, 0.001)
  }

  @Test
  fun calculatorEvaluator_liveTypingTrailingOperator() {
    // Trailing operators while user is actively typing should evaluate to the number so far
    assertEquals(50.0, CalculatorEvaluator.evaluate("50 +") ?: 0.0, 0.001)
    assertEquals(100.0, CalculatorEvaluator.evaluate("100 ×") ?: 0.0, 0.001)
  }

  @Test
  fun calculatorEvaluator_negativeNumbers() {
    assertEquals(5.0, CalculatorEvaluator.evaluate("-15 + 20") ?: 0.0, 0.001)
  }
}
