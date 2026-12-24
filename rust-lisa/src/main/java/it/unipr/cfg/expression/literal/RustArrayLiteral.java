package it.unipr.cfg.expression.literal;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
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
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.heap.MemoryAllocation;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Rust array literal.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustArrayLiteral extends NaryExpression {

	/**
	 * The declared type of the elements (e.g., {@code f32} in
	 * {@code let a: [f32; 2] = [1.5, 2.5];}), or {@link Untyped} if none.
	 */
	private Type innerTypeCastTo = Untyped.INSTANCE;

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
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		MemoryAllocation allocation = new MemoryAllocation(getStaticType(), getLocation(), true);
		AnalysisState<A> allocationState = analysis.smallStepSemantics(state, allocation, this);

		ExpressionSet containerExprs = allocationState.getExecutionExpressions();
		Type element = elementType(analysis, state, params);

		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression container : containerExprs) {
			HeapReference ref = new HeapReference(new ReferenceType(getStaticType()), container,
					getLocation());
			HeapDereference deref = new HeapDereference(getStaticType(), ref, getLocation());

			AnalysisState<A> startingState = allocationState;
			for (int i = 0; i < getSubExpressions().length; ++i) {
				Variable variable = new Variable(Untyped.INSTANCE, i + "", getLocation());
				AccessChild child = new AccessChild(getSubExpressions()[0].getStaticType(), deref, variable,
						getLocation());

				AnalysisState<A> tmp = result.bottomExecution();

				AnalysisState<A> accessedChildState = analysis.smallStepSemantics(startingState, child, this);
				for (SymbolicExpression childIdentifier : accessedChildState.getExecutionExpressions())
					for (SymbolicExpression exprParam : params[i]) {
						// the elements are converted to their type, if known
						// (e.g., x to u8 in [x, 2u8]), and otherwise they keep
						// their own (e.g., the ones of [1, 2, 3])
						SymbolicExpression value = RustTyper.typeLiterals(exprParam, element);
						if (element.isNumericType())
							value = RustTyper.type(value, element, analysis, startingState, this);
						tmp = tmp.lub(analysis.assign(startingState, childIdentifier, value, this));
					}

				startingState = tmp;
			}

			result = result.lub(analysis.smallStepSemantics(startingState, ref, this));
		}

		return result;
	}

	/**
	 * Yields the type of the elements, which Rust infers for all of them: the
	 * declared one (e.g., {@code f32} in
	 * {@code let a: [f32; 2] = [1.5, 2.5];}), or the one of the elements whose
	 * numeric type is known (e.g., {@code f32} in {@code [1.5f32, 2.5]}), if
	 * any, so that the literals without a suffix have it (see
	 * {@link RustTyper#typeLiterals}).
	 */
	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> Type elementType(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			ExpressionSet[] params)
			throws SemanticException {
		if (innerTypeCastTo.isNumericType())
			return innerTypeCastTo;
		Set<Type> known = new HashSet<>();
		for (ExpressionSet param : params)
			for (SymbolicExpression value : param)
				for (Type type : analysis.getRuntimeTypesOf(state, value, this))
					if (type.isNumericType() && !(type instanceof RustUnconstrainedInt)
							&& !(type instanceof RustUnconstrainedFloat))
						known.add(type);
		return known.size() == 1 ? known.iterator().next() : Untyped.INSTANCE;
	}

	/**
	 * Sets the declared type of the elements.
	 * 
	 * @param innerTypeCastTo the declared type of the elements
	 */
	public void setInnerTypeCastTo(Type innerTypeCastTo) {
		this.innerTypeCastTo = innerTypeCastTo;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
