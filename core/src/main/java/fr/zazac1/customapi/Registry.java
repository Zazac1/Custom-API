package fr.zazac1.customapi;

import java.util.*;
import java.util.function.*;

/** Client-thread directory. No persistence, networking or implicit authorization. */
public final class Registry<P> {
    public enum State { READY, ABSENT, UNREGISTERED, INCOMPATIBLE, UNKNOWN, DENIED, PENDING, EMPTY, FAILED, BUSY }
    public enum Scope { TITLE, LOCAL, REMOTE }
    public record Context(Scope scope, Map<String,String> values) {
        public Context {
            Objects.requireNonNull(scope);
            values = Map.copyOf(values);
        }
    }
    public record Request(String provider, String service, int version, String operation, Context context) {
        public Request {
            new Key(provider, service);
            Objects.requireNonNull(operation);
            Objects.requireNonNull(context);
            if (version < 1 || operation.isBlank()) throw new IllegalArgumentException("Invalid contract");
        }
    }
    public record Result<T>(State state, Optional<T> value) {
        public Result {
            Objects.requireNonNull(state);
            if ((state == State.READY) != value.isPresent()) throw new IllegalArgumentException("Invalid result");
        }
        public static <T> Result<T> of(T item) {
            return new Result<>(item == null ? State.EMPTY : State.READY, Optional.ofNullable(item));
        }
        public static <T> Result<T> status(State state) { return new Result<>(state, Optional.empty()); }
    }
    public record Service(String id, int version, Set<String> operations,
                          Function<Request,State> check, Function<Request,List<String>> read) {
        public Service {
            new Key("service", id);
            if (version < 1) throw new IllegalArgumentException("Invalid version");
            operations = Set.copyOf(operations);
            Objects.requireNonNull(check);
            Objects.requireNonNull(read);
        }
    }
    public record Descriptor<P>(String id, String version, String displayName, Key icon, int order,
                                Key action, BooleanSupplier modMenuReady,
                                Function<Context,State> access, BiFunction<P,Context,P> open,
                                List<Service> services) {
        public Descriptor {
            if (!id.matches("[a-z][a-z0-9_-]{1,63}") || version.isBlank() || displayName.isBlank())
                throw new IllegalArgumentException("Invalid module");
            if (action != null && !id.equals(action.namespace())) throw new IllegalArgumentException("Foreign action");
            Objects.requireNonNull(icon);
            Objects.requireNonNull(modMenuReady);
            Objects.requireNonNull(access);
            Objects.requireNonNull(open);
            services = List.copyOf(services);
            Set<String> keys = new HashSet<>();
            for (Service service : services)
                if (!keys.add(service.id() + "@" + service.version())) throw new IllegalArgumentException("Duplicate service");
        }
    }

    private final Map<String,String> installed;
    private final Map<String,Descriptor<P>> modules;
    private final Set<String> broken;
    private final Set<Key> active = new HashSet<>();

    public Registry(Map<String,String> installed, Collection<Descriptor<P>> entries, Set<String> invalid) {
        this.installed = Map.copyOf(installed);
        Set<String> bad = new HashSet<>(invalid);
        Map<String,Descriptor<P>> valid = new TreeMap<>();
        for (var entry : entries) {
            if (!entry.version().equals(installed.get(entry.id())) || valid.putIfAbsent(entry.id(), entry) != null)
                bad.add(entry.id());
        }
        bad.forEach(valid::remove);
        modules = Collections.unmodifiableMap(valid);
        broken = Set.copyOf(bad);
    }

    public Map<String,Descriptor<P>> modules() { return modules; }
    public State status(String provider) {
        if (!installed.containsKey(provider)) return State.ABSENT;
        if (broken.contains(provider)) return State.INCOMPATIBLE;
        return modules.containsKey(provider) ? State.READY : State.UNREGISTERED;
    }

    private <T> Result<T> guarded(Key key, Supplier<Result<T>> work) {
        if (!active.add(key)) return Result.status(State.BUSY);
        try { return Objects.requireNonNull(work.get()); }
        catch (RuntimeException | LinkageError failure) { return Result.status(State.FAILED); }
        finally { active.remove(key); }
    }

    public State availability(Key action, Context context) {
        Descriptor<P> module = modules.get(action.namespace());
        if (module == null) return status(action.namespace());
        if (!action.equals(module.action())) return State.UNKNOWN;
        try { return Objects.requireNonNull(module.access().apply(context)); }
        catch (RuntimeException | LinkageError failure) { return State.FAILED; }
    }

    /** The caller presents the returned screen only on success. */
    public Result<P> open(Key action, P parent, Context context) {
        return guarded(action, () -> {
            State state = availability(action, context);
            if (state != State.READY) return Result.status(state);
            return Result.of(modules.get(action.namespace()).open().apply(Objects.requireNonNull(parent), context));
        });
    }

    /** V1 service versions match exactly. Payloads are immutable local summaries. */
    public Result<List<String>> resolve(String provider, String service, int version, String operation, Context context) {
        State state = status(provider);
        if (state != State.READY) return Result.status(state);
        return guarded(new Key(provider, service), () -> {
            Request request = new Request(provider, service, version, operation, context);
            boolean known = false;
            for (Service entry : modules.get(provider).services()) {
                if (!entry.id().equals(service)) continue;
                known = true;
                if (entry.version() != version) continue;
                if (!entry.operations().contains(operation)) return Result.status(State.DENIED);
                State allowed = entry.check().apply(request);
                if (allowed != State.READY) return Result.status(allowed);
                var rows = List.copyOf(entry.read().apply(request));
                return rows.isEmpty() ? Result.status(State.EMPTY) : Result.of(rows);
            }
            return Result.status(known ? State.INCOMPATIBLE : State.UNKNOWN);
        });
    }
}
