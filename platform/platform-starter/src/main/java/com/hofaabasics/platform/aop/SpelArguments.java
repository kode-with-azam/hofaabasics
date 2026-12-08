package com.hofaabasics.platform.aop;

import java.lang.reflect.Method;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;

/** Evaluates a SpEL expression written by a developer in an annotation (never user input). */
public class SpelArguments {
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer names = new DefaultParameterNameDiscoverer();

    public String evaluate(String expression, JoinPoint jp, Object result) {
        Method method = ((MethodSignature) jp.getSignature()).getMethod();
        var context = new MethodBasedEvaluationContext(null, method, jp.getArgs(), names);
        context.setVariable("result", result);
        return String.valueOf(parser.parseExpression(expression).getValue(context));
    }
}