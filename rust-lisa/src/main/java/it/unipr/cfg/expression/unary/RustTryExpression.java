package it.unipr.cfg.expression.unary;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.AnalysisState.Error;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.Untyped;

/**
 * Rust error propagation expression (e.g., {@code half(v)?}), on an
 * {@code Option} or a {@code Result}. Either the operand holds a value
 * ({@code Some(v)} or {@code Ok(v)}), that is the value of the expression, or
 * it is the residual ({@code None} or {@code Err(e)}), that the function
 * returns. As {@code throw} in jlisa, the residual is moved to an error of the
 * analysis state, caught by a {@code return} of the residual reached through an
 * error edge (see {@code RustCodeMemberVisitor}). The values of {@code Option}
 * and {@code Result} are not modeled yet: the operand may be both, and the
 * value it holds is unknown.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustTryExpression extends UnaryExpression {

	/**
	 * Builds the error propagation expression.
	 *
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined (the
	 *                     {@code ?})
	 * @param expr     the operand, an {@code Option} or a {@code Result}
	 */
	public RustTryExpression(CFG cfg, CodeLocation location, Expression expr) {
		// TODO: the type of the value held by the operand, once Option and
		// Result are modeled
		super(cfg, location, "?", Untyped.INSTANCE, expr);
	}

	/**
	 * Yields the type of the errors raised by this expression, that is, of the
	 * residuals returned by the function, and caught by the {@code return} of
	 * the residual.
	 *
	 * @return the type of the residuals
	 */
	public static Untyped getResidualType() {
		return Untyped.INSTANCE;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		// the residual, returned by the function: as throw does, it is kept in
		// a variable of its own, forgetting the meta variables of the operand
		// that are not effective after the move
		Variable residual = new Variable(getResidualType(), "residual@" + getCFG().getDescriptor().getName(),
				getLocation());
		AnalysisState<A> returned = analysis.assign(state, residual, expr, this);
		returned = returned.forgetIdentifiers(getSubExpression().getMetaVariables(), this);
		returned = analysis.moveExecutionToError(returned, new Error(getResidualType(), this), this);

		// the value held by the operand, unknown
		AnalysisState<A> held = analysis.smallStepSemantics(state, new PushAny(getStaticType(), getLocation()), this);

		return held.lub(returned);
	}

	@Override
	public String toString() {
		return getSubExpression() + "?";
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
