package wump.domain

internal enum class Action(val flagValue: String) {
    READ("read"),
    WRITE("write"),
    EXECUTE("execute"),
}
