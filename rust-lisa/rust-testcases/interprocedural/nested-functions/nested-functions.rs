// functions declared in functions, visible in their whole blocks
fn helper(x : i32) -> i32 {
	x * 100
}

fn triple(x : i32) -> i32 {
	x * 3
}

// a body made of a function and an expression
fn other() -> i32 {
	fn helper(x : i32) -> i32 {
		x + 2
	}
	helper(1)
}

struct Square {
	side : i32
}

impl Square {
	fn area(&self) -> i32 {
		fn sq(x : i32) -> i32 {
			x * x
		}
		sq(self.side)
	}
}

fn main() {
	let a = helper(3); // 7, used before its declaration
	fn helper(x : i32) -> i32 {
		twice(x) + 1
	}
	fn twice(x : i32) -> i32 {
		fn inner(y : i32) -> i32 {
			y * 2
		}
		inner(x)
	}
	let b = other(); // 3
	let mut c = 0;
	{
		fn triple(x : i32) -> i32 {
			x - 1
		}
		c = triple(10); // 9
	}
	let d = triple(2); // 6, the one of the module again
	let s = Square { side : 4 };
	let e = s.area(); // 16
	let f = crate::helper(2); // 200
}
