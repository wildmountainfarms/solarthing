package me.retrodaredevil.notation;

import org.jspecify.annotations.NullMarked;

@NullMarked
public sealed interface Argument permits ArrayArgument, BooleanArgument, Node, NumberArgument, StringArgument {
}
