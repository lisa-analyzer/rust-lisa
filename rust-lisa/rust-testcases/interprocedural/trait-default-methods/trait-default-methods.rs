trait Shape {
	fn sides(&self) -> i32;

	// default methods, used by the types that do not define them
	fn name(&self) -> i32 {
		0
	}

	fn clamp(&self, x : i32) -> i32 {
		if x > 100 {
			return 100;
		}
		let mut i = x;
		while i < 0 {
			i = i + 1;
		}
		i
	}

	fn base() -> i32 {
		10
	}

	fn greet(&self) {
		println!("Hello!");
	}
}

struct Square {
	side : i32
}

struct Triangle {
	side : i32
}

impl Shape for Square {
	fn sides(&self) -> i32 {
		4
	}
}

impl Shape for Triangle {
	fn sides(&self) -> i32 {
		3
	}

	// overrides the default method
	fn name(&self) -> i32 {
		3
	}

	// overrides the default associated function
	fn base() -> i32 {
		30
	}
}

fn main() {
	let s = Square { side : 2 };
	let t = Triangle { side : 1 };
	let a = s.name(); // 0
	let b = t.name(); // 3
	let c = s.clamp(500); // 100
	let d = s.clamp(-4); // 0
	let e = t.clamp(7); // 7
	let f = Shape::base(); // 10
	let g = s.sides() + t.sides(); // 7
	let h = Square::base(); // 10
	let i = Triangle::base(); // 30
	let j = <Square as Shape>::base(); // 10
	let k = <Triangle as Shape>::base(); // 30
	s.greet();
}
