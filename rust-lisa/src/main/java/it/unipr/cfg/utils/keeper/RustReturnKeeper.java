package it.unipr.cfg.utils.keeper;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.type.Untyped;

/**
 * Rust return expression keeper. This expression is a placeholder for a return.
 * It is an Expression only to avoid changing to the return type of too many
 * methods in {@link it.unipr.frontend.visitor.RustCodeMemberVisitor}.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustReturnKeeper extends UnaryExpression {

	/**
	 * Builds the return expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner
	 */
	public RustReturnKeeper(CFG cfg, CodeLocation location,
			Expression expr) {
		super(cfg, location, "return", Untyped.INSTANCE, expr);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		// Left intentionally blank. This expression is a placeholder for return
		// statement, but it is then substituted by Return and Ret statement
		// before starting the analysis.
		throw new IllegalStateException("A RustReturnKeeper was not changed to a Return or a Ret"
				+ "statement at line " + getLocation());
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
