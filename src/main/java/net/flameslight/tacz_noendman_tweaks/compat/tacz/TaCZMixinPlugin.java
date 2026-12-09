package net.flameslight.tacz_noendman_tweaks.compat.tacz;

import net.minecraftforge.fml.loading.LoadingModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Mixin config plugin of the TaCZ tweaks: applies their mixins only when TaCZ is installed, and adds the idle tick
 * guard around TaCZ's per-tick handler calls in LivingEntity.tick (see guardTaczTickHandler).
 * It uses only ASM and class names as strings, so it loads no game or TaCZ class while LivingEntity is transformed.
 */
public final class TaCZMixinPlugin implements IMixinConfigPlugin {

    /*
        TaCZ's mod id. A literal, so TaCZCompat (which reads ModList, not ready yet at mixin time) is not loaded here.
     */
    private static final String TACZ_MOD_ID = "tacz";

    /* A plain log4j logger. ModLogger reads the config, which must not load at mixin time. */
    private static final Logger LOGGER = LogManager.getLogger("tacz_noendman_tweaks");

    /* The mixin whose postApply on LivingEntity adds the guard. */
    private static final String IDLE_TICK_MIXIN = "net.flameslight.tacz_noendman_tweaks.mixin.tacz.LivingEntityIdleTickMixin";

    /* TaCZ's mixin that merges onTickServerSide into LivingEntity. */
    private static final String TACZ_LIVING_ENTITY_MIXIN = "com.tacz.guns.mixin.common.LivingEntityMixin";

    /* The annotation Mixin puts on every method it merges, naming the mixin it came from. */
    private static final String MIXIN_MERGED = "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";

    private static final String CALLBACK_INFO = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";

    private static final String HANDLER_DESC = "(L" + CALLBACK_INFO + ";)V";

    /* Mixin renames the handler with a changing prefix, so only the end of its name is fixed. */
    private static final String HANDLER_SUFFIX = "onTickServerSide";

    private static final String HOOK_OWNER = "net/flameslight/tacz_noendman_tweaks/compat/tacz/TaCZIdleTickSkip";

    private static final String HOOK_NAME = "shouldSkip";

    private static final String HOOK_DESC = "(Lnet/minecraft/world/entity/LivingEntity;)Z";

    /* Extra room given to the analyzer, in case Mixin left maxStack or maxLocals low. Restored afterwards. */
    private static final int ANALYZER_EXTRA_SLOTS = 64;

    /* How many instructions before and after a rejected call rejectShape writes to the log. */
    private static final int DUMP_BEFORE = 20;

    private static final int DUMP_AFTER = 6;

    /*
        Whether TaCZ is in the mod list, read once when the mixin config loads.
     */
    private boolean taczPresent;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        this.taczPresent = mods != null && mods.getModFileById(TACZ_MOD_ID) != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    /**
     * Applies a TaCZ tweak mixin only when TaCZ is installed.
     *
     * @param targetClassName the target class
     * @param mixinClassName  the mixin class
     * @return true when TaCZ is installed
     */
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return this.taczPresent;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    /**
     * Adds the idle tick guard after LivingEntityIdleTickMixin is applied. Mixin calls postApply after all mixins on
     * the target are applied, TaCZ's included, so TaCZ's merged handler and its call in tick are already there.
     *
     * @param targetClassName the target class name
     * @param targetClass     the target class, after all mixins were applied
     * @param mixinClassName  the mixin that was applied
     * @param mixinInfo       the mixin's info
     */
    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (IDLE_TICK_MIXIN.equals(mixinClassName))
            guardTaczTickHandler(targetClass);
    }

    /**
     * Wraps every call to TaCZ's onTickServerSide handler in "if (!TaCZIdleTickSkip.shouldSkip(this)) { ... }".
     * TaCZ injects at RETURN of LivingEntity.tick, and Mixin adds one call before each return of the method, so there
     * can be more than one call (Forge's tick has an early return). Each guard sits before that call's new CallbackInfo,
     * so a skipped tick makes no callback object either. All calls are checked before any is changed. When any step
     * does not find what it expects, one warning is logged and the class is left unchanged, so TaCZ runs as without
     * this mod.
     *
     * @param target the LivingEntity class node
     */
    private static void guardTaczTickHandler(ClassNode target) {
        MethodNode handler = findTaczTickHandler(target);
        if (handler == null) {
            LOGGER.warn("TaCZ NoEndMan Tweaks: TaCZ's per-tick handler was not found in LivingEntity. The idle tick skip is off.");
            return;
        }

        List<MethodNode> callers = new ArrayList<>();
        List<MethodInsnNode> calls = new ArrayList<>();
        for (MethodNode method : target.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode invoke && invoke.owner.equals(target.name)
                        && invoke.name.equals(handler.name) && invoke.desc.equals(handler.desc)) {
                    if ((method.access & Opcodes.ACC_STATIC) != 0) {
                        LOGGER.warn("TaCZ NoEndMan Tweaks: TaCZ's per-tick handler is called from a static method. The idle tick skip is off.");
                        return;
                    }
                    callers.add(method);
                    calls.add(invoke);
                }
            }
        }
        if (calls.isEmpty()) {
            LOGGER.warn("TaCZ NoEndMan Tweaks: no call to TaCZ's per-tick handler was found. The idle tick skip is off.");
            return;
        }

        /* Find every block start first, while the methods are still unchanged, then insert the guards. */
        List<AbstractInsnNode> starts = new ArrayList<>();
        for (int i = 0; i < calls.size(); i++) {
            AbstractInsnNode start = findCallbackBlockStart(target.name, callers.get(i), calls.get(i));
            if (start == null) {
                LOGGER.warn("TaCZ NoEndMan Tweaks: a call to TaCZ's per-tick handler has an unexpected shape. The idle tick skip is off.");
                return;
            }
            starts.add(start);
        }

        for (int i = 0; i < calls.size(); i++) {
            MethodNode caller = callers.get(i);
            LabelNode skip = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, HOOK_NAME, HOOK_DESC, false));
            guard.add(new JumpInsnNode(Opcodes.IFNE, skip));
            caller.instructions.insertBefore(starts.get(i), guard);
            caller.instructions.insert(calls.get(i), skip);
            caller.maxStack = Math.max(caller.maxStack, 1);
        }
    }

    /**
     * Finds TaCZ's merged onTickServerSide handler: the one method with the handler descriptor, a name ending in
     * onTickServerSide, and a MixinMerged annotation naming TaCZ's LivingEntityMixin.
     *
     * @param target the LivingEntity class node
     * @return the handler, or null when not exactly one method matches
     */
    private static MethodNode findTaczTickHandler(ClassNode target) {
        MethodNode found = null;

        for (MethodNode method : target.methods) {
            if (HANDLER_DESC.equals(method.desc) && method.name.endsWith(HANDLER_SUFFIX)
                    && (isMergedFrom(method.visibleAnnotations) || isMergedFrom(method.invisibleAnnotations))) {
                if (found != null)
                    return null;
                found = method;
            }
        }
        return found;
    }

    /**
     * Tells whether one of the annotations is a MixinMerged annotation naming TaCZ's LivingEntityMixin.
     *
     * @param annotations a method's annotations, or null
     * @return true when the method was merged from TaCZ's LivingEntityMixin
     */
    private static boolean isMergedFrom(List<AnnotationNode> annotations) {
        if (annotations == null)
            return false;
        for (AnnotationNode annotation : annotations) {
            if (!MIXIN_MERGED.equals(annotation.desc) || annotation.values == null)
                continue;
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                if ("mixin".equals(annotation.values.get(i)) && TACZ_LIVING_ENTITY_MIXIN.equals(annotation.values.get(i + 1)))
                    return true;
            }
        }
        return false;
    }

    /**
     * Finds where the instructions that pass TaCZ's CallbackInfo to the handler begin. Mixin writes one of two shapes:
     * <ul>
     *     <li>Shared: when the inject lands at more than one return, Mixin builds one CallbackInfo at the start of the
     *     method and stores it in a local. Each call is then "this" load, CallbackInfo local load, call. The start is
     *     the "this" load.</li>
     *     <li>Inline: with a single return, the call is preceded by its own new CallbackInfo. The start is that
     *     new CallbackInfo, or the "this" load right before it.</li>
     * </ul>
     * The start must have an empty operand stack, and so must the point right after the call, so jumping from the start
     * to after the call is valid. In the shared shape the CallbackInfo is still built once per tick, since the skip is
     * decided only at the end of the tick.
     *
     * @param owner  the internal name of the class
     * @param method the method that calls the handler
     * @param call   the handler call
     * @return the first instruction of the block, or null when the shape is not the expected one
     */
    private static AbstractInsnNode findCallbackBlockStart(String owner, MethodNode method, MethodInsnNode call) {
        if (call.getNext() == null)
            return rejectShape("the call is the last instruction", method, call, null);

        AbstractInsnNode infoLoad = previousReal(call);
        AbstractInsnNode thisLoad = infoLoad == null ? null : previousReal(infoLoad);
        boolean shared = infoLoad instanceof VarInsnNode info && info.getOpcode() == Opcodes.ALOAD && info.var != 0
                && thisLoad instanceof VarInsnNode self && self.getOpcode() == Opcodes.ALOAD && self.var == 0;

        AbstractInsnNode newInfo = null;
        if (!shared) {
            newInfo = call.getPrevious();
            while (newInfo != null && !(newInfo instanceof TypeInsnNode type
                    && type.getOpcode() == Opcodes.NEW && CALLBACK_INFO.equals(type.desc))) {
                newInfo = newInfo.getPrevious();
            }
            if (newInfo == null)
                return rejectShape("no new CallbackInfo before the call", method, call, null);
            for (AbstractInsnNode insn = newInfo.getNext(); insn != call; insn = insn.getNext()) {
                boolean otherCall = insn instanceof MethodInsnNode invoke
                        && !(CALLBACK_INFO.equals(invoke.owner) && "<init>".equals(invoke.name));
                if (otherCall || insn instanceof JumpInsnNode || isReturnOrThrow(insn.getOpcode()))
                    return rejectShape("another call, jump or return between new CallbackInfo and the call", method, call, null);
            }
        }

        Frame<BasicValue>[] frames;
        int maxStack = method.maxStack;
        int maxLocals = method.maxLocals;
        try {
            method.maxStack = maxStack + ANALYZER_EXTRA_SLOTS;
            method.maxLocals = maxLocals + ANALYZER_EXTRA_SLOTS;
            frames = new Analyzer<>(new BasicInterpreter()).analyze(owner, method);
        } catch (AnalyzerException e) {
            return rejectShape("the analyzer failed (" + e.getMessage() + ")", method, call, null);
        } finally {
            method.maxStack = maxStack;
            method.maxLocals = maxLocals;
        }

        if (!hasEmptyStack(frames, method, call.getNext()))
            return rejectShape("the stack is not empty after the call", method, call, frames);
        if (shared) {
            if (hasEmptyStack(frames, method, thisLoad))
                return thisLoad;
            return rejectShape("the stack is not empty before the shared CallbackInfo call", method, call, frames);
        }
        if (hasEmptyStack(frames, method, newInfo))
            return newInfo;

        AbstractInsnNode before = newInfo.getPrevious();
        while (before != null && before.getOpcode() < 0)
            before = before.getPrevious();
        if (before instanceof VarInsnNode load && load.getOpcode() == Opcodes.ALOAD && load.var == 0
                && hasEmptyStack(frames, method, before))
            return before;
        return rejectShape("no instruction with an empty stack before new CallbackInfo", method, call, frames);
    }

    /**
     * Logs why a handler call was rejected, with the instructions around it, so the shape can be fixed from one log.
     * Each instruction is written as index, opcode number, operand and, when known, the operand stack size before it.
     * Labels, line numbers and frames are left out.
     *
     * @param reason the check that failed
     * @param method the method that calls the handler
     * @param call   the handler call
     * @param frames the analyzer frames, or null when there are none
     * @return always null, so callers can return it directly
     */
    private static AbstractInsnNode rejectShape(String reason, MethodNode method, MethodInsnNode call, Frame<BasicValue>[] frames) {
        AbstractInsnNode first = call;
        for (int real = 0; first.getPrevious() != null && real < DUMP_BEFORE; ) {
            first = first.getPrevious();
            if (first.getOpcode() >= 0)
                real++;
        }
        StringBuilder dump = new StringBuilder();
        int after = -1;
        for (AbstractInsnNode insn = first; insn != null && after < DUMP_AFTER; insn = insn.getNext()) {
            if (insn == call)
                after = 0;
            if (insn.getOpcode() < 0)
                continue;
            if (after >= 0)
                after++;
            int index = method.instructions.indexOf(insn);
            dump.append("\n  ").append(index).append(insn == call ? " >> " : "    ").append(insn.getOpcode());
            if (insn instanceof MethodInsnNode invoke)
                dump.append(' ').append(invoke.owner).append('.').append(invoke.name).append(invoke.desc);
            else if (insn instanceof TypeInsnNode type)
                dump.append(' ').append(type.desc);
            else if (insn instanceof VarInsnNode var)
                dump.append(" var ").append(var.var);
            if (frames != null) {
                Frame<BasicValue> frame = frames[index];
                dump.append(frame == null ? "  (unreachable)" : "  stack " + frame.getStackSize());
            }
        }
        LOGGER.warn("TaCZ NoEndMan Tweaks: rejected a call to TaCZ's per-tick handler in {}{}: {}{}",
                method.name, method.desc, reason, dump);
        return null;
    }

    /**
     * Finds the nearest real instruction before another one, skipping labels, line numbers and frames.
     *
     * @param insn the instruction to start from
     * @return the previous real instruction, or null when there is none
     */
    private static AbstractInsnNode previousReal(AbstractInsnNode insn) {
        AbstractInsnNode previous = insn.getPrevious();
        while (previous != null && previous.getOpcode() < 0)
            previous = previous.getPrevious();
        return previous;
    }

    /**
     * Tells whether an opcode ends the method: a return or a throw.
     *
     * @param opcode the opcode, negative for labels, line numbers and frames
     * @return true for IRETURN to RETURN and ATHROW
     */
    private static boolean isReturnOrThrow(int opcode) {
        return (opcode >= Opcodes.IRETURN && opcode <= Opcodes.RETURN) || opcode == Opcodes.ATHROW;
    }

    /**
     * Tells whether the operand stack is empty right before an instruction.
     *
     * @param frames the analyzer frames of the method
     * @param method the method
     * @param insn   the instruction
     * @return true when the instruction is reachable and the stack before it is empty
     */
    private static boolean hasEmptyStack(Frame<BasicValue>[] frames, MethodNode method, AbstractInsnNode insn) {
        Frame<BasicValue> frame = frames[method.instructions.indexOf(insn)];
        return frame != null && frame.getStackSize() == 0;
    }
}
