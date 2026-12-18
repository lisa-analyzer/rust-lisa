trait Shape {
	fn sides(&self) -> i32;

	fn twice(&self) -> i32 {
		self.sides() * 2
	}
}

struct Square {
	side : i32
}

impl Square {
	fn area(&self) -> i32 {
		self.side * self.side
	}

	fn grow(&mut self, d : i32) {
		self.side = self.side + d;
	}

	fn into_side(self) -> i32 {
		self.side
	}
}

impl Shape for Square {
	fn sides(&self) -> i32 {
		4
	}
}

struct Triangle {
	side : i32
}

impl Shape for Triangle {
	fn sides(&self) -> i32 {
		3
	}
}

// methods called as functions, on their receiver
fn main() {
	let mut s = Square { side : 2 };
	let t = Triangle { side : 1 };
	let a = Square::sides(&s); // 4
	let b = <Square as Shape>::sides(&s); // 4
	let c = Shape::sides(&t); // 3
	let d = Square::area(&s); // 4
	Square::grow(&mut s, 3);
	let e = s.side; // 5
	let f = Square::twice(&s); // 8
	let g = Shape::twice(&t); // 6
	let r = &s;
	let h = Square::area(r); // 25
	let i = Square::into_side(s); // 5
}
