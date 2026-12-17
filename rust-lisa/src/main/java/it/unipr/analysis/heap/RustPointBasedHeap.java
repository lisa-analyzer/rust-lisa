package it.unipr.analysis.heap;

import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.heap.HeapDomain.HeapReplacement;
import it.unive.lisa.analysis.heap.pointbased.FieldSensitivePointBasedHeap;
import it.unive.lisa.lattices.heap.allocations.HeapEnvWithFields;
import it.unive.lisa.lattices.heap.allocations.StackAllocationSite;
import it.unive.lisa.symbolic.value.Identifier;
import java.util.List;

/**
 * The field-sensitive point-based heap of LiSA, where a pointer to a field (or
 * an element) of a value is a reference to it. Rust values (e.g., tuples and
 * structs) are allocated on the stack, so that LiSA copies them when assigned
 * (value semantics), copying also the fields they point to. A pointer to a
 * field is instead built only by a reference to it (e.g., {@code &mut t.0}):
 * when assigned, the pointer is copied, so that the reference aliases the
 * field.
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
}
