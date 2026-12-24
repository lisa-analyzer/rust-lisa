package it.unipr.cfg.expression.literal;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.Global;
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
import it.unive.lisa.symbolic.value.GlobalVariable;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Rust struct literal.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustStructLiteral extends NaryExpression {

	/**
	 * Computes the semantics of a struct literal.
	 * 
	 * @param location        the codelocation where this semantics is going to
	 *                            be calculated
	 * @param type            the type of this struct literal
	 * @param pp              the program point of where this statement's
	 *                            semantic is going to be calculated
	 * @param <A>             the type of {@link AbstractLattice}
	 * @param <D>             the type of {@link AbstractDomain}
	 * @param interprocedural the interprocedural analysis of the program to
	 *                            analyze
	 * @param state           the analysis state where the expression is to be
	 *                            evaluated
	 * @param keys            the name of each sub-expression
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
			AnalysisState<A> state, String[] keys, Expression[] subExprs,
			ExpressionSet[] params, StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		// a struct variant of an enum (e.g., WebEvent::Click) is named after
		// the variant, while a struct of a module (e.g., geometry::Point) after
		// its path
		String structName = type.toString();
		int last = structName.lastIndexOf("::");
		if (last >= 0 && RustEnumType.has(structName.substring(0, last)))
			structName = structName.substring(last + 2);

		Collection<Global> globals = RustStructType.get(structName).getUnit().getInstanceGlobals(true);

		MemoryAllocation allocation = new MemoryAllocation(type, location, true);
		AnalysisState<A> allocationState = analysis.smallStepSemantics(state, allocation, pp);

		ExpressionSet containers = allocationState.getExecutionExpressions();

		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression container : containers) {
			HeapReference ref = new HeapReference(new ReferenceType(type), container, location);
			HeapDereference deref = new HeapDereference(type, ref, location);

			AnalysisState<A> startingState = allocationState;

			for (int i = 0; i < keys.length; ++i) {
				Expression expression = subExprs[i];
				Type expressionType = expression.getStaticType();
				String key = keys[i];

				Optional<Global> optionalGlobal = globals.stream().filter(
						g -> key.equals(g.getName())
								&& (expressionType.canBeAssignedTo(g.getStaticType())
										|| g.getStaticType().canBeAssignedTo(expressionType)))
						.findFirst();
				if (optionalGlobal.isPresent()) {
					Global accessedGlobal = optionalGlobal.get();
					GlobalVariable variable = accessedGlobal.toSymbolicVariable(location);

					AccessChild child = new AccessChild(subExprs[i].getStaticType(), deref, variable,
							location);

					AnalysisState<A> tmp = result.bottomExecution();

					AnalysisState<A> accessedChildState = analysis.smallStepSemantics(startingState, child, pp);
					for (SymbolicExpression childIdentifier : accessedChildState.getExecutionExpressions())
						for (SymbolicExpression exprParam : params[i])
							// a literal without a suffix has the type of the
							// field (e.g., 2.5 in P { x: 2.5 } with x: f32)
							tmp = tmp.lub(analysis.assign(startingState, childIdentifier,
									RustTyper.typeLiterals(exprParam, accessedGlobal.getStaticType()), pp));

					startingState = tmp;
				} else
					throw new IllegalAccessError("The field " + key + " in struct "
							+ RustStructType.get(type.toString()) + " does not exists");
			}

			result = result.lub(analysis.smallStepSemantics(startingState, ref, pp));
		}

		return result;
	}

	private String[] keys;

	/**
	 * Build the tuple literal.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param struct   the struct type of this literal
	 * @param keys     the keys used to identify fields of this struct literal
	 * @param values   the values inside the literal
	 */
	public RustStructLiteral(CFG cfg, CodeLocation location, RustStructType struct, String[] keys,
			Expression[] values) {
		super(cfg, location, struct.toString(), struct, values);
		this.keys = keys;
	}

	@Override
	public String toString() {
		return getStaticType() + "{"
				+ Arrays.asList(getSubExpressions()).stream().map(e -> e.toString()).collect(Collectors.joining(", "))
				+ "}";
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {

		return semantic(getLocation(), this, getStaticType(), interprocedural, state, keys, getSubExpressions(), params,
				expressions);
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
