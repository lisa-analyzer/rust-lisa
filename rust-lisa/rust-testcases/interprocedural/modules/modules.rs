mod geometry {
	pub struct Point {
		pub x : i32,
		pub y : i32
	}

	impl Point {
		pub fn new(x : i32, y : i32) -> Point {
			Point { x : x, y : y }
		}

		pub fn sum(&self) -> i32 {
			helper(self.x) + self.y
		}
	}

	pub fn double(v : i32) -> i32 {
		helper(v) * 2
	}

	fn helper(v : i32) -> i32 {
		v
	}

	pub mod inner {
		pub fn triple(v : i32) -> i32 {
			v * 3
		}

		pub fn up(v : i32) -> i32 {
			super::helper(v) + 1
		}

		pub fn origin() -> super::Point {
			super::Point::new(0, 7)
		}
	}

	pub trait Area {
		fn area(&self) -> i32;
	}
}

struct Square {
	side : i32
}

impl geometry::Area for Square {
	fn area(&self) -> i32 {
		self.side * self.side
	}
}

// not the helper of geometry
fn helper(v : i32) -> i32 {
	v + 100
}

use geometry::inner::triple;
use geometry::{Point, double as twice};
use geometry::Area;

fn main() {
	let a = geometry::double(2); // 4
	let b = helper(1); // 101
	let c = geometry::inner::triple(2); // 6
	let d = triple(3); // 9
	let e = twice(5); // 10
	let f = self::helper(2); // 102
	let g = crate::geometry::double(3); // 6
	let h = geometry::inner::up(4); // 5

	let p = Point::new(1, 2);
	let i = p.sum(); // 3
	let q = geometry::Point { x : 5, y : 6 };
	let j = q.x; // 5
	let o = geometry::inner::origin();
	let k = o.y; // 7

	let s = Square { side : 3 };
	let l = s.area(); // 9
}
