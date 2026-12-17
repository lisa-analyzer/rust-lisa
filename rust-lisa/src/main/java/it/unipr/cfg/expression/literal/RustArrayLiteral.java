package it.unipr.cfg.expression.literal;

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
import it.unive.lisa.type.Type;
import java.util.Arrays;

/**
 * Rust array literal.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustArrayLiteral extends NaryExpression {

	/**
	 * Build the array literal.
	 * 
	 * @param cfg        the {@link CFG} where this literal lies
	 * @param location   the location where this literal is defined
	 * @param staticType the static type of the array
	 * @param values     the values inside the literal
	 */
	public RustArrayLiteral(CFG cfg, CodeLocation location, Type staticType, Expression... values) {
		super(cfg, location, "[]", staticType, values);
	}

	@Override
	public String toString() {
		return Arrays.toString(getSubExpressions());
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {
		// TODO too coarse
		return state.topExecution();
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
