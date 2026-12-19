// recursions entered with exact values are unrolled call by call, the other
// ones are solved with a fixpoint
fn fact(n : i32) -> i32 {
	if n <= 1 {
		return 1;
	}
	n * fact(n - 1)
}

fn fib(n : i32) -> i32 {
	if n < 2 {
		return n;
	}
	fib(n - 1) + fib(n - 2)
}

fn even(n : i32) -> i32 {
	if n == 0 {
		return 1;
	}
	odd(n - 1)
}

fn odd(n : i32) -> i32 {
	if n == 0 {
		return 0;
	}
	even(n - 1)
}

fn countdown(c : &mut i32, n : i32) {
	if n > 0 {
		*c = *c + 1;
		countdown(c, n - 1);
	}
}

struct Counter {
	step : i32
}

impl Counter {
	fn times(&self, n : i32) -> i32 {
		if n <= 0 {
			return 0;
		}
		self.step + self.times(n - 1)
	}
}

fn main() {
	let a = fact(4); // 24
	let k = 3;
	let b = fact(k); // 6
	let c = fib(4); // 3
	let d = even(3); // 0
	let mut e = 0;
	countdown(&mut e, 3); // 3
	let s = Counter { step : 2 };
	let f = s.times(3); // 6
	let u = unknown();
	let g = fact(u); // [1, +Inf]
}
