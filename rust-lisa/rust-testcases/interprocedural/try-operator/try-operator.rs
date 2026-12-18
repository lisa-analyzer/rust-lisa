struct Counter {
	n : i32
}

fn half(v : i32) -> Option<i32> {
	if v % 2 == 0 {
		Some(v / 2)
	} else {
		None
	}
}

fn check(v : i32) -> Result<i32, i32> {
	if v > 0 {
		Ok(v)
	} else {
		Err(v)
	}
}

fn quarter(v : i32) -> Option<i32> {
	let h = half(v)?;
	half(h)
}

fn step(c : &mut Counter, v : i32) -> Option<i32> {
	c.n = 1;
	let h = half(v)?;
	c.n = 2;
	half(h)?;
	c.n = 3;
	if half(h)? > 0 {
		c.n = 4;
	}
	Some(h)
}

fn sum(a : i32, b : i32) -> Result<i32, i32> {
	Ok(check(a)? + check(b)?)
}

fn first(v : i32) -> Option<i32> {
	if v > 2 {
		return Some(half(v)? + 1);
	}
	let mut i = 0;
	while half(i)? < 10 {
		i = i + 1;
	}
	Some(i)
}

fn main() -> Result<(), i32> {
	let a = quarter(8);
	let mut c = Counter { n : 0 };
	let b = step(&mut c, 3);
	let n = c.n; // [1, 4]
	let s = sum(1, 2);
	let f = first(4);
	let g = first(1);
	let x = check(5)?;
	let y = 7; // 7
	Ok(())
}
