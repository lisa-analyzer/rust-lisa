package it.unipr.cfg.expression.binary;

import it.unipr.cfg.expression.RustRangeFullExpression;
import it.unipr.cfg.expression.literal.RustInteger;
import it.unipr.cfg.expression.unary.RustRangeFromExpression;
import it.unipr.cfg.expression.unary.RustRangeToExpression;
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
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.type.Untyped;

/**
 * Rust array access expression (e.g., x[y]).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustArrayAccess extends BinaryExpression {

	/**
	 * Builds the array access expression.
	 * 
	 * @param cfg        the {@link CFG} where this expression lies
	 * @param location   the location where this expression is defined
	 * @param identifier the identifier of the array
	 * @param access     the expression that lead to the integer position
	 */
	public RustArrayAccess(CFG cfg, CodeLocation location, Expression identifier,
			Expression access) {
		super(cfg, location, "[]", access.getStaticType(), identifier, access);
	}

	@Override
	public String toString() {
		return getLeft() + "[" + getRight() + "]";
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
		AnalysisState<A> result = state.bottomExecution();

		AnalysisState<A> rec = analysis.smallStepSemantics(state, left, this);
		if (isPrefixSlice())
			// a slice starting from the first element (e.g., arr[..] or
			// arr[..2]) is a view of the array with the same indexes, so that
			// &arr[..] is the same as &arr
			return rec;
		else if (isSlice())
			// TODO the other slices (e.g., arr[1..]) are views of the array
			// with shifted indexes, that are not modeled
			return analysis.smallStepSemantics(rec, new PushAny(Untyped.INSTANCE, getLocation()), this);

		for (SymbolicExpression expr : rec.getExecutionExpressions()) {
			AnalysisState<A> tmp = analysis.smallStepSemantics(rec,
					new AccessChild(Untyped.INSTANCE,
							new HeapDereference(getStaticType(), expr, getLocation()), right, getLocation()),
					this);
			result = result.lub(tmp);
		}

		return result;
	}

	/**
	 * Yields whether this access is a slice (e.g., {@code arr[..]} or
	 * {@code arr[1..3]}).
	 *
	 * @return whether this access is a slice
	 */
	public boolean isSlice() {
		Expression index = getRight();
		return index instanceof RustRangeFullExpression || index instanceof RustRangeToExpression
				|| index instanceof RustRangeFromExpression || index instanceof RustRangeExpression;
	}

	/**
	 * Yields whether this access is a slice starting from the first element of
	 * the array (e.g., {@code arr[..]}, {@code arr[..2]} or {@code arr[0..2]}).
	 *
	 * @return whether this access is a slice starting from the first element
	 */
	public boolean isPrefixSlice() {
		Expression index = getRight();
		if (index instanceof RustRangeFullExpression || index instanceof RustRangeToExpression)
			return true;
		return index instanceof RustRangeExpression
				&& ((RustRangeExpression) index).getLeft() instanceof RustInteger
				&& Integer.valueOf(0).equals(((RustInteger) ((RustRangeExpression) index).getLeft()).getValue());
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
