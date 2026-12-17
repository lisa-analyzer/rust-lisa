package it.unipr.cfg.expression.literal;

import it.unipr.cfg.expression.literal.enums.RustEnumTupleLiteral;
import it.unipr.cfg.type.composite.RustTupleType;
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
import it.unive.lisa.program.cfg.ProgramPoint;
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
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Rust tuple literal.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustTupleLiteral extends NaryExpression {

	/**
	 * Computes the semantic of the TupleLiteral, wheter it is a
	 * {@link RustTupleLiteral} or a {@link RustEnumTupleLiteral}.
	 * 
	 * @param location        the codelocation where this semantics is going to
	 *                            be calculated
	 * @param type            the type of this tuple literal
	 * @param pp              the program point of where this statement's
	 *                            semantic is going to be calculated
	 * @param <A>             the type of {@link AbstractLattice}
	 * @param <D>             the type of {@link AbstractDomain}
	 * @param interprocedural the interprocedural analysis of the program to
	 *                            analyze
	 * @param state           the analysis state where the expression is to be
	 *                            evaluated
	 * @param subExprs        the sub-expression contained in this statement
	 * @param params          the symbolic expressions representing the computed
	 *                            values of the sub-expressions of this
	 *                            expression
	 * @param expressions     the cache where analysis states of intermediate
	 *                            expressions are stored and that can be
	 *                            accessed to query for post-states of
	 *                            parameters expressions
	 * 
	 * @return the {@link AnalysisState} representing the abstract result of the
	 *             execution of this expression
	 * 
	 * @throws SemanticException if something goes wrong during the computation
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> semantic(
			CodeLocation location, ProgramPoint pp,
			Type type, InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state, Expression[] subExprs,
			ExpressionSet[] params, StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		MemoryAllocation allocation = new MemoryAllocation(type, location, true);
		AnalysisState<A> allocationState = analysis.smallStepSemantics(state, allocation, pp);

		ExpressionSet containerExprs = allocationState.getExecutionExpressions();

		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression container : containerExprs) {
			HeapReference ref = new HeapReference(new ReferenceType(type), container, location);
			HeapDereference deref = new HeapDereference(type, ref, location);

			AnalysisState<A> startingState = allocationState;
			for (int i = 0; i < subExprs.length; ++i) {
				Type tupleComponentType = ((RustTupleType) type).getTypes().get(i);

				if (tupleComponentType.canBeAssignedTo(subExprs[i].getStaticType())) {
					Variable variable = new Variable(tupleComponentType, i + "", location);
					AccessChild child = new AccessChild(subExprs[i].getStaticType(), deref, variable,
							location);
					AnalysisState<A> accessedChildState = analysis.smallStepSemantics(startingState, child, pp);

					AnalysisState<A> tmp = state.bottomExecution();
					for (SymbolicExpression childIdentifier : accessedChildState.getExecutionExpressions())
						for (SymbolicExpression exprParam : params[i])
							tmp = tmp.lub(analysis.assign(startingState, childIdentifier, exprParam, pp));

					startingState = tmp;
				} else
					throw new IllegalAccessError(
							"Element " + i + " of the tuple " + location + " cannot be found");
			}

			result = result.lub(analysis.smallStepSemantics(startingState, ref, pp));
		}

		return result;
	}

	/**
	 * Build the tuple literal.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param types    the static types of the tuples elements
	 * @param values   the values inside the literal
	 */
	public RustTupleLiteral(CFG cfg, CodeLocation location, Type[] types, Expression[] values) {
		super(cfg, location, "()", RustTupleType.lookup(new RustTupleType(Arrays.asList(types))), values);
	}

	@Override
	public String toString() {
		return "("
				+ Arrays.asList(getSubExpressions()).stream().map(e -> e.toString()).collect(Collectors.joining(", "))
				+ ")";
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {

		return semantic(getLocation(), this, getStaticType(), interprocedural, state, getSubExpressions(), params,
				expressions);
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
