package it.unipr.cfg.pattern;

import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.program.cfg.statement.literal.Literal;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.UnaryExpression;
import it.unive.lisa.symbolic.value.operator.binary.ComparisonEq;
import it.unive.lisa.symbolic.value.operator.unary.NumericNegation;
import java.util.List;

/**
 * A literal pattern (e.g., {@code 3}, {@code -1}, {@code 'a'} or {@code true}),
 * matching the values equal to the literal.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustLiteralPattern extends RustPattern {

	private final SymbolicExpression constant;

	private final String text;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 * @param literal  the literal
	 * @param negative whether the literal is preceded by {@code -}
	 */
	public RustLiteralPattern(CodeLocation location, Literal<?> literal, boolean negative) {
		super(location);
		Constant value = new Constant(literal.getStaticType(), literal.getValue(), location);
		this.constant = negative
				? new UnaryExpression(literal.getStaticType(), value, NumericNegation.INSTANCE, location)
				: value;
		this.text = (negative ? "-" : "") + literal;
	}

	/**
	 * Yields the value of the literal.
	 *
	 * @return the value of the literal
	 */
	public SymbolicExpression getConstant() {
		return constant;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		return analysis.smallStepSemantics(state, new BinaryExpression(RustBooleanType.getInstance(), value,
				constant, ComparisonEq.INSTANCE, pp.getLocation()), pp);
	}

	@Override
	public boolean isIrrefutable() {
		return false;
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return List.of();
	}

	@Override
	public String toString() {
		return text;
	}
}
