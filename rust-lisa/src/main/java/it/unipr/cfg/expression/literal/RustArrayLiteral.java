package it.unipr.cfg.expression.literal;

import it.unipr.cfg.RustTyper;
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

/**
 * Rust array literal.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustArrayLiteral extends NaryExpression {

	private Type innerTypeCastTo;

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
		innerTypeCastTo = staticType;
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
					for (SymbolicExpression exprParam : params[i])
						tmp = tmp.lub(analysis.assign(startingState, childIdentifier,
								RustTyper.type(exprParam, innerTypeCastTo, analysis, startingState, this),
								this));

				startingState = tmp;
			}

			result = result.lub(analysis.smallStepSemantics(startingState, ref, this));
		}

		return result;
	}

	/**
	 * Sets the type to which cast the inner type to.
	 * 
	 * @param innerTypeCastTo the type to cast to
	 */
	public void setInnerTypeCastTo(Type innerTypeCastTo) {
		this.innerTypeCastTo = innerTypeCastTo;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
