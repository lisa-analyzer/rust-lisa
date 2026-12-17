package it.unipr.cfg.expression.comparison;

import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.operator.binary.LogicalAnd;
import it.unive.lisa.type.Type;

/**
 * Rust and expression (e.g., {@code x && y}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustAndExpression extends BinaryExpression {

	/**
	 * Builds the and expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustAndExpression(CFG cfg, CodeLocation location,
			Expression left, Expression right) {
		super(cfg, location, "&&", RustBooleanType.getInstance(), left, right);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		// true && right is right (e.g., in the guard of an arm of a match
		// whose pattern matches any value, followed by a condition): the
		// constant true is not decided by the domains, that would not refine
		// the state on the false branch
		if (left instanceof Constant && Boolean.TRUE.equals(((Constant) left).getValue()))
			return analysis.smallStepSemantics(state, right, this);

		AnalysisState<A> result = state.bottomExecution();

		for (Type leftType : analysis.getRuntimeTypesOf(state, left, this))
			for (Type rightType : analysis.getRuntimeTypesOf(state, right, this)) {
				if (leftType.canBeAssignedTo(rightType) && rightType.canBeAssignedTo(leftType))
					result = result
							.lub(analysis.smallStepSemantics(state,
									new it.unive.lisa.symbolic.value.BinaryExpression(getStaticType(),
											left, right, LogicalAnd.INSTANCE, getLocation()),
									this));
			}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
