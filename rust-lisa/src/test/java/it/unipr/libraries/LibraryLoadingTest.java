package it.unipr.libraries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unipr.cfg.type.numeric.integer.signed.RustI8Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU32Type;
import it.unipr.frontend.RustFeatures;
import it.unipr.frontend.RustTypeSystem;
import it.unipr.libraries.LibrarySpecificationParser.LibraryParsingException;
import it.unipr.libraries.loader.Library;
import it.unipr.libraries.loader.Runtime;
import it.unive.lisa.program.ClassUnit;
import it.unive.lisa.program.CodeUnit;
import it.unive.lisa.program.ConstantGlobal;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.SourceCodeLocation;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.cfg.CodeMember;
import it.unive.lisa.program.cfg.NativeCFG;
import java.math.BigInteger;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import org.antlr.v4.runtime.CharStreams;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;

public class LibraryLoadingTest {

	private static Program program() {
		return new Program(new RustFeatures(), new RustTypeSystem());
	}

	@Test
	public void testAllSpecificationsLoad() {
		LibrarySpecificationProvider.load();
		Collection<String> names = LibrarySpecificationProvider.getAvailableUnits();
		assertFalse(names.isEmpty());

		// every class and every library is created, with the constructs of
		// its methods
		for (String name : names) {
			Program program = program();
			Unit unit = LibrarySpecificationProvider.importUnit(program, name);
			assertNotNull(unit, name);
			assertSame(unit, program.getUnit(name), name);
			Collection<CodeMember> members = unit instanceof ClassUnit
					? ((ClassUnit) unit).getInstanceCodeMembers(false)
					: unit.getCodeMembers();
			assertFalse(members.isEmpty(), name);
			for (CodeMember member : members)
				assertTrue(member instanceof NativeCFG, name + ": " + member);
		}
	}

	@Test
	public void testModels() {
		LibrarySpecificationProvider.load();
		Program program = program();

		Unit cmp = LibrarySpecificationProvider.importUnit(program, "std::cmp");
		assertTrue(cmp instanceof CodeUnit);
		assertEquals(Set.of("max", "min"), names(cmp.getCodeMembers()));

		ClassUnit i32 = (ClassUnit) LibrarySpecificationProvider.importUnit(program, "i32");
		assertEquals(Set.of("abs", "max", "min", "pow"), names(i32.getInstanceCodeMembers(false)));
		// the unsigned types have no abs
		ClassUnit u8 = (ClassUnit) LibrarySpecificationProvider.importUnit(program, "u8");
		assertEquals(Set.of("max", "min", "pow"), names(u8.getInstanceCodeMembers(false)));
		ClassUnit f64 = (ClassUnit) LibrarySpecificationProvider.importUnit(program, "f64");
		assertEquals(Set.of("abs", "max", "min"), names(f64.getInstanceCodeMembers(false)));

		// importing twice yields the same unit, and a module that is not
		// modeled has no unit
		assertSame(cmp, LibrarySpecificationProvider.importUnit(program, "std::cmp"));
		assertNull(LibrarySpecificationProvider.importUnit(program, "std::mem"));
	}

	@Test
	public void testImportOnDemand() {
		LibrarySpecificationProvider.load();
		Program program = program();

		// the classes with a method named abs are the signed integer and the
		// floating point types
		LibrarySpecificationProvider.importClassesWithMethod(program, "abs");
		Set<String> units = new TreeSet<>();
		for (Unit unit : program.getUnits())
			units.add(unit.getName());
		assertEquals(Set.of("i8", "i16", "i32", "i64", "i128", "isize", "f32", "f64"), units);
	}

	@Test
	public void testConstants() {
		LibrarySpecificationProvider.load();
		Program program = program();

		// the constants of the integer types, of all the bits of the types
		assertEquals(-128, value(program, "i8", "MIN"));
		assertEquals(127, value(program, "i8", "MAX"));
		assertEquals(-2147483648, value(program, "i32", "MIN"));
		assertEquals(2147483647, value(program, "i32", "MAX"));
		assertEquals(Long.MIN_VALUE, value(program, "i64", "MIN"));
		assertEquals(Long.MIN_VALUE, value(program, "isize", "MIN"));
		assertEquals(0, value(program, "u8", "MIN"));
		assertEquals(4294967295L, value(program, "u32", "MAX"));
		assertEquals(BigInteger.ONE.shiftLeft(64).subtract(BigInteger.ONE), value(program, "usize", "MAX"));
		assertEquals(BigInteger.ONE.shiftLeft(127).negate(), value(program, "i128", "MIN"));
		assertEquals(BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE), value(program, "u128", "MAX"));
		assertEquals(16, value(program, "u16", "BITS"));
		assertEquals(RustU32Type.INSTANCE,
				((ConstantGlobal) program.getUnit("u16").getGlobal("BITS")).getConstant().getStaticType());
		assertEquals(RustI8Type.INSTANCE,
				((ConstantGlobal) program.getUnit("i8").getGlobal("MAX")).getConstant().getStaticType());
	}

	@Test
	public void testRejectedSpecifications() {
		String i8 = "it.unipr.cfg.type.numeric.integer.signed.RustI8Type::INSTANCE";
		String u8 = "it.unipr.cfg.type.numeric.integer.unsigned.RustU8Type::INSTANCE";
		String f64 = "it.unipr.cfg.type.numeric.floating.RustF64Type::INSTANCE";

		// the values of constants are in the ranges of their types
		assertThrows(LibraryParsingException.class, () -> read("class i8:\n\tfield MAX type " + i8 + " default 128"));
		assertThrows(LibraryParsingException.class, () -> read("class i8:\n\tfield MIN type " + i8 + " default -129"));
		assertThrows(LibraryParsingException.class, () -> read("class u8:\n\tfield MIN type " + u8 + " default -1"));
		// only constants of integer (or bool) types have values, and instance
		// fields have none
		assertThrows(LibraryParsingException.class, () -> read("class f64:\n\tfield MAX type " + f64 + " default 1"));
		assertThrows(LibraryParsingException.class, () -> read("class u8:\n\tfield MAX type " + u8 + " default \"a\""));
		assertThrows(LibraryParsingException.class,
				() -> read("class u8:\n\tinstance field v type " + u8 + " default 1"));
		// syntax errors, classes of types that are neither primitive ones nor
		// ranges, and variadic parameters
		assertThrows(LibraryParsingException.class, () -> read("class u8 field"));
		assertThrows(LibraryParsingException.class, () -> read("class Point:\n\tfield X type " + u8 + " default 1"));
		assertThrows(LibraryParsingException.class, () -> read(
				"library std.m:\n\tlocation std.m\n\tmethod f: it.unipr.libraries.cmp.Max\n\t\ttype " + u8
						+ "\n\t\tparam *x type " + u8));

		// the bounds of the ranges are accepted
		Runtime runtime = read("class i8:\n\tfield MIN type " + i8 + " default -128\n\tfield MAX type " + i8
				+ " default 127\nclass u8:\n\tfield MAX type " + u8 + " default 255").getLeft();
		assertEquals(2, runtime.getClasses().size());
	}

	private static Pair<Runtime, Collection<Library>> read(String spec) {
		return LibrarySpecificationProvider.readSpecification("test.txt", CharStreams.fromString(spec));
	}

	private static Object value(Program program, String type, String name) {
		Unit unit = LibrarySpecificationProvider.importUnit(program, type);
		return ((ConstantGlobal) unit.getGlobal(name)).getConstant().getValue();
	}

	@Test
	public void testCrateUnitsWin() {
		LibrarySpecificationProvider.load();
		Program program = program();

		// a unit of the program with the name of a library (e.g., a module
		// of the crate) is not replaced by the library
		CodeUnit crate = new CodeUnit(new SourceCodeLocation("crate.rs", 1, 1), program, "std::cmp");
		program.addUnit(crate);
		assertNull(LibrarySpecificationProvider.importUnit(program, "std::cmp"));
		assertSame(crate, program.getUnit("std::cmp"));
	}

	private static Set<String> names(Collection<CodeMember> members) {
		Set<String> names = new TreeSet<>();
		for (CodeMember member : members)
			names.add(member.getDescriptor().getName());
		return names;
	}
}
