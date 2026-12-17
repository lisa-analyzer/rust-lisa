package it.unipr.cfg.pattern;

import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.operator.binary.LogicalAnd;
import it.unive.lisa.symbolic.value.operator.binary.LogicalOr;
import it.unive.lisa.type.Untyped;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntFunction;

/**
 * A Rust pattern, as found in the arms of a {@code match}, in
 * {@code if let}/{@code while let}, in {@code let} and in {@code for}. A
 * pattern is not a value: a value is matched against it, binding the variables
 * of the pattern to the corresponding parts of the value, and yielding the
 * condition under which the value matches the pattern.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public abstract class RustPattern {

	private final CodeLocation location;

	/**
	 * Builds the pattern.
	 *
	 * @param location the location of the pattern
	 */
	protected RustPattern(CodeLocation location) {
		this.location = location;
	}

	/**
	 * Yields the location of this pattern.
	 *
	 * @return the location
	 */
	public CodeLocation getLocation() {
		return location;
	}

	/**
	 * Matches {@code value} against this pattern: the variables of this pattern
	 * are bound to the corresponding parts of {@code value}, and the execution
	 * expression of the returned state is the (boolean) condition under which
	 * {@code value} matches this pattern.
	 *
	 * @param <A>      the kind of {@link AbstractLattice} produced by the
	 *                     domain {@code D}
	 * @param <D>      the kind of {@link AbstractDomain} to run during the
	 *                     analysis
	 * @param state    the state where the value has been computed
	 * @param value    the value to match
	 * @param analysis the analysis
	 * @param pp       the program point where the matching happens
	 *
	 * @return the state where the variables of this pattern are bound, whose
	 *             execution expression is the condition of the matching
	 *
	 * @throws SemanticException if something goes wrong during the computation
	 */
	public abstract <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException;

	/**
	 * Yields whether any value matches this pattern (e.g., {@code _}, a
	 * variable, or a tuple of them).
	 *
	 * @return whether this pattern is irrefutable
	 */
	public abstract boolean isIrrefutable();

	/**
	 * Yields the sub-patterns of this pattern.
	 *
	 * @return the sub-patterns
	 */
	public abstract List<RustPattern> getSubPatterns();

	/**
	 * Yields the names of the variables bound by this pattern.
	 *
	 * @return the names of the variables
	 */
	public Set<String> getBindings() {
		Set<String> result = new TreeSet<>();
		for (RustPattern sub : getSubPatterns())
			result.addAll(sub.getBindings());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		return obj != null && getClass() == obj.getClass() && toString().equals(obj.toString());
	}

	@Override
	public int hashCode() {
		return toString().hashCode();
	}

	/**
	 * Yields the condition holding for any value.
	 *
	 * @param location the location of the condition
	 *
	 * @return the condition {@code true}
	 */
	protected static Constant always(CodeLocation location) {
		return new Constant(RustBooleanType.getInstance(), true, location);
	}

	/**
	 * Yields a condition whose value is unknown.
	 *
	 * @param location the location of the condition
	 *
	 * @return the unknown condition
	 */
	protected static PushAny unknown(CodeLocation location) {
		return new PushAny(RustBooleanType.getInstance(), location);
	}

	/**
	 * Yields the conjunction of two conditions.
	 *
	 * @param left     the first condition
	 * @param right    the second condition
	 * @param location the location of the conjunction
	 *
	 * @return the conjunction
	 */
	protected static SymbolicExpression and(SymbolicExpression left, SymbolicExpression right,
			CodeLocation location) {
		if (isAlways(left))
			return right;
		if (isAlways(right))
			return left;
		return new BinaryExpression(RustBooleanType.getInstance(), left, right, LogicalAnd.INSTANCE, location);
	}

	private static boolean isAlways(SymbolicExpression condition) {
		return condition instanceof Constant && Boolean.TRUE.equals(((Constant) condition).getValue());
	}

	/**
	 * Yields a state whose execution expression is the disjunction of the
	 * execution expressions of {@code state}. Each execution expression is a
	 * condition under which the value matches (e.g., one for each alternative
	 * of a pattern), but LiSA treats them as possible values of the same
	 * condition: on the false branch, it would assume that one of them does not
	 * hold, while none of them holds.
	 *
	 * @param <A>      the kind of {@link AbstractLattice} produced by the
	 *                     domain {@code D}
	 * @param <D>      the kind of {@link AbstractDomain} to run during the
	 *                     analysis
	 * @param state    the state
	 * @param analysis the analysis
	 * @param pp       the program point where the matching happens
	 *
	 * @return the state whose execution expression is the disjunction
	 *
	 * @throws SemanticException if something goes wrong during the computation
	 */
	protected static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> anyOf(
			AnalysisState<A> state,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		if (state.getExecutionExpressions().size() <= 1)
			return state;

		// the execution expressions are a hash set, whose iteration order
		// changes from one run to another: they are sorted so that the
		// disjunction is always the same
		List<SymbolicExpression> conditions = new ArrayList<>(state.getExecutionExpressions().elements());
		conditions.sort(Comparator.comparing(SymbolicExpression::toString));
		return disjunction(state, conditions, analysis, pp);
	}

	/**
	 * Yields a state whose execution expression is the disjunction of some
	 * conditions, in the given order.
	 *
	 * @param <A>        the kind of {@link AbstractLattice} produced by the
	 *                       domain {@code D}
	 * @param <D>        the kind of {@link AbstractDomain} to run during the
	 *                       analysis
	 * @param state      the state
	 * @param conditions the conditions, none of them repeated
	 * @param analysis   the analysis
	 * @param pp         the program point where the matching happens
	 *
	 * @return the state whose execution expression is the disjunction
	 *
	 * @throws SemanticException if something goes wrong during the computation
	 */
	protected static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> disjunction(
			AnalysisState<A> state,
			List<SymbolicExpression> conditions,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		if (conditions.isEmpty())
			return state;

		SymbolicExpression disjunction = null;
		for (SymbolicExpression condition : conditions)
			disjunction = disjunction == null ? condition
					: new BinaryExpression(RustBooleanType.getInstance(), disjunction, condition, LogicalOr.INSTANCE,
							pp.getLocation());
		return analysis.smallStepSemantics(state, disjunction, pp);
	}

	/**
	 * Matches the parts of a value against the corresponding patterns (e.g.,
	 * the elements of a tuple), yielding the conjunction of their conditions.
	 *
	 * @param <A>      the kind of {@link AbstractLattice} produced by the
	 *                     domain {@code D}
	 * @param <D>      the kind of {@link AbstractDomain} to run during the
	 *                     analysis
	 * @param state    the state where the matching starts
	 * @param parts    the expression accessing the {@code i}-th part of the
	 *                     value
	 * @param patterns the patterns
	 * @param analysis the analysis
	 * @param pp       the program point where the matching happens
	 *
	 * @return the state where the variables of all patterns are bound, whose
	 *             execution expression is the conjunction of their conditions
	 *
	 * @throws SemanticException if something goes wrong during the computation
	 */
	protected static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> matchAll(
			AnalysisState<A> state,
			IntFunction<SymbolicExpression> parts,
			List<RustPattern> patterns,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		CodeLocation location = pp.getLocation();
		SymbolicExpression condition = always(location);
		AnalysisState<A> current = state;
		for (int i = 0; i < patterns.size(); i++) {
			AnalysisState<A> accessed = analysis.smallStepSemantics(current, parts.apply(i), pp);
			AnalysisState<A> matched = current.bottomExecution();
			for (SymbolicExpression part : accessed.getExecutionExpressions())
				matched = matched.lub(patterns.get(i).match(accessed, part, analysis, pp));
			matched = anyOf(matched, analysis, pp);

			for (SymbolicExpression partCondition : matched.getExecutionExpressions())
				condition = and(condition, partCondition, location);
			current = matched;
		}

		return analysis.smallStepSemantics(current, condition, pp);
	}

	/**
	 * Matches unknown values against some patterns, binding their variables to
	 * unknown values, and yields an unknown condition. This is used for the
	 * patterns whose values are not modeled (yet), like the variants of enums.
	 *
	 * @param <A>      the kind of {@link AbstractLattice} produced by the
	 *                     domain {@code D}
	 * @param <D>      the kind of {@link AbstractDomain} to run during the
	 *                     analysis
	 * @param state    the state where the matching starts
	 * @param patterns the patterns
	 * @param analysis the analysis
	 * @param pp       the program point where the matching happens
	 *
	 * @return the state where the variables of all patterns are bound, whose
	 *             execution expression is an unknown condition
	 *
	 * @throws SemanticException if something goes wrong during the computation
	 */
	protected static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> matchUnknown(
			AnalysisState<A> state,
			List<RustPattern> patterns,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		CodeLocation location = pp.getLocation();
		AnalysisState<A> current = state;
		for (RustPattern pattern : patterns)
			current = pattern.match(current, new PushAny(Untyped.INSTANCE, location), analysis, pp);
		return analysis.smallStepSemantics(current, unknown(location), pp);
	}
}
