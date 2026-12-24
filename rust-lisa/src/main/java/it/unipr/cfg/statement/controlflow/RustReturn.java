package it.unipr.cfg.statement.controlflow;

import it.unipr.cfg.RustTyper;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Return;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;

/**
 * The return of a value from a Rust function, with {@code return} or as the
 * value of its body, where a literal without a suffix has the return type of
 * the function (e.g., {@code 2.5} is an {@code f32} in {@code fn half() -> f32
 * { 2.5 }}, see {@link RustTyper#typeLiterals}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustReturn extends Return {

	/**
	 * Builds the return.
	 *
	 * @param cfg        the cfg in which this return lies
	 * @param location   the location of this return
	 * @param expression the returned value
	 */
	public RustReturn(CFG cfg, CodeLocation location, Expression expression) {
		super(cfg, location, expression);
	}

	@Override
	public Statement withValue(Expression value) {
		return new RustReturn(getCFG(), getLocation(), value);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		return super.fwdUnarySemantics(interprocedural, state,
				RustTyper.typeLiterals(expr, getCFG().getDescriptor().getReturnType()), expressions);
	}
}
