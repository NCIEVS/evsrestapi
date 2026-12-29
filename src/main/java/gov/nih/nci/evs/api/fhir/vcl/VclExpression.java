package gov.nih.nci.evs.api.fhir.vcl;

import java.util.List;
import java.util.Objects;

/**
 * A parsed VCL expression: a small immutable tree that keeps the generated ANTLR types out of the
 * rest of the code. {@link VclParser} builds it; {@code VclComposeConverterR5} turns it into an R5
 * ValueSet compose.
 *
 * <p>Each leaf carries the code system that applies to it: the {@code (system)} written in front of
 * it, or of the nearest bracketed group around it. A system written in front of one operand of
 * {@code ,}, {@code ;} or {@code -} applies to that operand only. A leaf with no system has a null
 * system; how to resolve it is the caller's choice.
 */
public sealed interface VclExpression {

  /**
   * A single code, e.g. {@code C3224}.
   *
   * @param system the code system, or null if none was written
   * @param code the code
   */
  record Code(VclSystem system, String code) implements VclExpression {

    /**
     * Instantiates a {@link Code}.
     *
     * @param system the code system, or null if none was written
     * @param code the code
     */
    public Code {
      Objects.requireNonNull(code, "code");
    }
  }

  /**
   * A filter, {@code property operator value}, e.g. {@code concept<<C3224}.
   *
   * @param system the code system, or null if none was written
   * @param property the property, e.g. {@code concept}
   * @param operator the operator
   * @param value the value: a code, a regular expression, or a value set URI
   */
  record Filter(VclSystem system, String property, VclOperator operator, String value)
      implements VclExpression {

    /**
     * Instantiates a {@link Filter}.
     *
     * @param system the code system, or null if none was written
     * @param property the property
     * @param operator the operator
     * @param value the value
     */
    public Filter {
      Objects.requireNonNull(property, "property");
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(value, "value");
    }
  }

  /**
   * Codes matching every operand: {@code A,B,...}.
   *
   * @param operands the operands, two or more
   */
  record AllOf(List<VclExpression> operands) implements VclExpression {

    /**
     * Instantiates an {@link AllOf}.
     *
     * @param operands the operands
     */
    public AllOf {
      operands = List.copyOf(operands);
    }
  }

  /**
   * Codes matching any operand: {@code A;B;...}.
   *
   * @param operands the operands, two or more
   */
  record AnyOf(List<VclExpression> operands) implements VclExpression {

    /**
     * Instantiates an {@link AnyOf}.
     *
     * @param operands the operands
     */
    public AnyOf {
      operands = List.copyOf(operands);
    }
  }

  /**
   * Codes matching the included expression but not the excluded one: {@code A-B}.
   *
   * @param included the expression whose codes are kept
   * @param excluded the expression whose codes are removed
   */
  record Excluding(VclExpression included, VclExpression excluded) implements VclExpression {

    /**
     * Instantiates an {@link Excluding}.
     *
     * @param included the expression whose codes are kept
     * @param excluded the expression whose codes are removed
     */
    public Excluding {
      Objects.requireNonNull(included, "included");
      Objects.requireNonNull(excluded, "excluded");
    }
  }
}
