export {};

// Create the log decorator (standard TypeScript 5 decorators)
function log(originalMethod: any, context: ClassMethodDecoratorContext) {
  const methodName = String(context.name);

  // Replacement function: log, call the real method, log the result
  return function (this: any, ...args: any[]) {
    console.log(`Calling ${methodName} with arguments: ${args.join(", ")}`);
    const result = originalMethod.call(this, ...args);
    console.log(`Result: ${result}`);
    return result;
  };
}

// Create the Calculator class
class Calculator {
  @log
  add(a: number, b: number): number {
    return a + b;
  }

  @log
  multiply(a: number, b: number): number {
    return a * b;
  }
}

// Call the methods
const calc = new Calculator();
calc.add(10, 20);
console.log();
calc.multiply(4, 5);
