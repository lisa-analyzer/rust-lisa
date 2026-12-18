package it.unipr.cfg.program.unit;

import it.unipr.cfg.type.composite.enums.RustEnumVariant;
import it.unive.lisa.program.ClassUnit;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.cfg.CodeLocation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rust compilation unit for enums.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustEnumUnit extends ClassUnit {

	/**
	 * The variants of the enum, by name, in their order of declaration
	 */
	private final Map<String, RustEnumVariant> variants;

	/**
	 * Construct the {@link RustEnumUnit} object.
	 * 
	 * @param location the location where the enum is define within the source
	 *                     file
	 * @param program  the program to which add this ClassUnit
	 * @param name     the name of the compilation unit
	 * @param sealed   true if the compilation unit is sealead
	 */
	public RustEnumUnit(CodeLocation location, Program program, String name, boolean sealed) {
		super(location, program, name, sealed);
		variants = new LinkedHashMap<>();
	}

	/**
	 * Yields the variants of the enum, in their order of declaration.
	 * 
	 * @return the variants
	 */
	public Collection<RustEnumVariant> getVariants() {
		return new ArrayList<>(variants.values());
	}

	/**
	 * Yields the variant of the enum with the given name.
	 * 
	 * @param name the name of the variant
	 * 
	 * @return the variant, or {@code null} if the enum has no variant with that
	 *             name
	 */
	public RustEnumVariant getVariant(String name) {
		return variants.get(name);
	}

	/**
	 * Yields the index of the variant of the enum with the given name, in the
	 * order of declaration of the variants (i.e., its discriminant, by
	 * default).
	 * 
	 * @param name the name of the variant
	 * 
	 * @return the index, or {@code -1} if the enum has no variant with that
	 *             name
	 */
	public int getVariantIndex(String name) {
		List<String> names = new ArrayList<>(variants.keySet());
		return names.indexOf(name);
	}

	/**
	 * Adds a variant to the enum.
	 * 
	 * @param name    the name of the variant
	 * @param variant the variant
	 */
	public void addVariant(String name, RustEnumVariant variant) {
		variants.put(name, variant);
	}

}
