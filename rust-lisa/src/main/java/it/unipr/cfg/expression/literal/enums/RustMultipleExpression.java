package it.unipr.cfg.expression.literal.enums;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.NaryExpression;
import it.unive.lisa.program.cfg.statement.Statement;
import java.util.Arrays;
import org.apache.commons.lang3.StringUtils;

/**
 * Rust multiple expression separated by a comma (e.g.: a, b, c ). This class
 * has a package visibility because it should not be used by other class but
 * only by {@link RustEnumTupleLiteral} and {@link RustEnumStructLiteral}
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
class RustMultipleExpression extends NaryExpression {

	private ExpressionSet[] symbolicExpressions;

	/**
	 * Build the multiple name resolution.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param values   the values inside the literal with the first element the
	 *                     path resolution
	 */
	public RustMultipleExpression(CFG cfg, CodeLocation location, Expression[] values) {
		super(cfg, location, ",", values);
	}

	@Override
	public String toString() {
		return StringUtils.join(Arrays.asList(getSubExpressions()), ",");
	}

	/**
	 * Yields the symbolic expression computed by the semantics. Note that this
	 * function will lead a null values if it is being called before
	 * expressionSemantics.
	 * 
	 * @return an array of sets of symbolic expressions
	 */
	public ExpressionSet[] getSymbolicExpression() {
		return symbolicExpressions;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {

		symbolicExpressions = params;

		return state;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
