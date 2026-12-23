package it.unipr.analysis.heap;

import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.SemanticOracle;
import it.unive.lisa.analysis.heap.HeapDomain.HeapReplacement;
import it.unive.lisa.analysis.heap.pointbased.FieldSensitivePointBasedHeap;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.lattices.heap.allocations.AllocationSite;
import it.unive.lisa.lattices.heap.allocations.HeapEnvWithFields;
import it.unive.lisa.lattices.heap.allocations.StackAllocationSite;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.Identifier;
import it.unive.lisa.symbolic.value.Variable;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import org.apache.commons.lang3.tuple.Pair;

/**
 * The field-sensitive point-based heap of LiSA, where a pointer to a field (or
 * an element) of a value is a reference to it. Rust values (e.g., tuples and
 * structs) are allocated on the stack, so that LiSA copies them when assigned
 * (value semantics), copying also the fields they point to. A pointer to a
 * field is instead built only by a reference to it (e.g., {@code &mut t.0}):
 * when assigned, the pointer is copied, so that the reference aliases the
 * field. A field holding a value in memory (e.g., the tuple {@code t.1} of
 * {@code t = (1, (2, 3))}) is read as the locations it points to, so that
 * assigning it to a variable copies the value (e.g., {@code let w = t.1;}), or
 * the reference it holds. A value that is one of more values on the stack
 * (e.g., {@code p} after {@code let mut p = P { v: 1 }; if k > 0 { p = P { v: 3
 * }; }}) is copied as the lub of them (see
 * {@link #assign(HeapEnvWithFields, Identifier, SymbolicExpression, ProgramPoint, SemanticOracle)}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustPointBasedHeap extends FieldSensitivePointBasedHeap {

	@Override
	public HeapEnvWithFields shallowCopy(
			HeapEnvWithFields state,
			Identifier id,
			StackAllocationSite site,
			List<HeapReplacement> replacements)
			throws SemanticException {
		if (site.getField() != null)
			return store(state, id, site);
		return super.shallowCopy(state, id, site, replacements);
	}

	/**
	 * {@inheritDoc}<br>
	 * <br>
	 * A value assigned from more locations on the stack (e.g., {@code get(p)},
	 * with {@code p} pointing to the values of both branches of {@code let mut
	 * p = P { v: 1 }; if k > 0 { p = P { v: 3 }; }}) is copied as the lub of
	 * them: LiSA copies each of them in the same clone (named after the
	 * assigned identifier), replacing its fields with the ones of each location
	 * in turn, so that only the ones of the last location are kept (e.g.,
	 * {@code p.v} is {@code 1}, or {@code 3}, in {@code get}). Their
	 * replacements are merged instead (see {@link #merge(List)}), so that the
	 * clone holds the lub of the fields of the locations. Since the locations
	 * copied are also the targets of the replacements, they hold the lub as
	 * well: a loss of precision for the identifiers pointing to only some of
	 * them (e.g., {@code x}, after copying {@code *r}, with {@code r} pointing
	 * to {@code x} or to {@code y}).<br>
	 * <br>
	 * A field (or an element) assigned to a variable that holds a pointer
	 * (e.g., {@code t.1}, holding the tuple of {@code t = (1, (2, 3))}) is
	 * assigned as the locations it points to, as a variable holding a pointer
	 * is: a value in memory is copied (e.g., {@code let w = t.1;}), a reference
	 * is copied as a pointer, aliasing the referenced location. LiSA assigns
	 * instead the field itself, that is not a pointer, and the variable points
	 * to nothing.
	 */
	@Override
	public Pair<HeapEnvWithFields, List<HeapReplacement>> assign(
			HeapEnvWithFields state,
			Identifier id,
			SymbolicExpression expression,
			ProgramPoint pp,
			SemanticOracle oracle)
			throws SemanticException {
		SymbolicExpression rhs = expression.removeTypingExpressions();
		if (state.isBottom() || !(id instanceof Variable) || rhs instanceof Identifier
				|| !rhs.mightNeedRewriting()) {
			Pair<HeapEnvWithFields, List<HeapReplacement>> assigned = super.assign(state, id, expression, pp,
					oracle);
			return Pair.of(assigned.getLeft(), merge(assigned.getRight()));
		}

		Pair<HeapEnvWithFields, List<HeapReplacement>> sss = smallStepSemantics(state, expression, pp, oracle);
		ExpressionSet locations = rewrite(sss.getLeft(), rhs, pp, oracle);
		if (locations.elements().stream().noneMatch(l -> holdsPointer(sss.getLeft(), l))) {
			Pair<HeapEnvWithFields, List<HeapReplacement>> assigned = super.assign(state, id, expression, pp,
					oracle);
			return Pair.of(assigned.getLeft(), merge(assigned.getRight()));
		}

		// each location is assigned as an identifier, that LiSA resolves to
		// the locations it points to
		HeapEnvWithFields result = state.bottom();
		List<HeapReplacement> replacements = new LinkedList<>(sss.getRight());
		for (SymbolicExpression location : locations) {
			Pair<HeapEnvWithFields, List<HeapReplacement>> assigned = super.assign(sss.getLeft(), id, location, pp,
					oracle);
			result = result.lub(assigned.getLeft());
			replacements.addAll(assigned.getRight());
		}

		return Pair.of(result, merge(replacements));
	}

	/**
	 * Yields the given replacements of an assignment, where the ones replacing
	 * the same identifier (e.g., a field of the clone of a value copied from
	 * more locations, see
	 * {@link #assign(HeapEnvWithFields, Identifier, SymbolicExpression, ProgramPoint, SemanticOracle)})
	 * are merged into one, from all their sources to all their targets, in
	 * place of the first one: applied in turn, the last one would overwrite the
	 * identifier with its sources only. The replacements with no targets
	 * (forgetting their sources) are kept as they are.
	 */
	private static List<HeapReplacement> merge(List<HeapReplacement> replacements) {
		List<HeapReplacement> merged = new LinkedList<>();
		for (HeapReplacement replacement : replacements) {
			HeapReplacement same = replacement.getTargets().isEmpty() ? null
					: merged.stream().filter(m -> !Collections.disjoint(m.getTargets(), replacement.getTargets()))
							.findFirst().orElse(null);
			if (same == null) {
				HeapReplacement copy = new HeapReplacement();
				replacement.getSources().forEach(copy::addSource);
				replacement.getTargets().forEach(copy::addTarget);
				merged.add(copy);
			} else {
				replacement.getSources().forEach(same::addSource);
				replacement.getTargets().forEach(same::addTarget);
			}
		}
		return merged;
	}

	/**
	 * Yields whether the given location is a field (or an element) holding a
	 * pointer in the given state.
	 */
	private static boolean holdsPointer(HeapEnvWithFields state, SymbolicExpression location) {
		return location instanceof AllocationSite && ((AllocationSite) location).getField() != null
				&& state.knowsIdentifier((Identifier) location);
	}
}
