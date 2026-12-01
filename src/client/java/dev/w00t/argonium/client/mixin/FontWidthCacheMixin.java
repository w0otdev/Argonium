package dev.w00t.argonium.client.mixin;

import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.FontWidthCache;
import dev.w00t.argonium.config.W00tConfig;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StringSplitter.class)
public abstract class FontWidthCacheMixin {
    @Unique
    private final FontWidthCache w00t$widthCache = new FontWidthCache();

    @Shadow
    public abstract float stringWidth(String text);

    @Inject(method = "stringWidth(Ljava/lang/String;)F", at = @At("HEAD"), cancellable = true)
    private void w00t$lookupCachedStringWidth(String text, CallbackInfoReturnable<Float> cir) {
        if (!W00tConfig.get().isFontWidthCacheEnabled()) {
            return;
        }
        float cached = this.w00t$widthCache.get(text);
        if (!Float.isNaN(cached)) {
            W00tStats.fontWidthCacheHits.increment();
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "stringWidth(Ljava/lang/String;)F", at = @At("RETURN"))
    private void w00t$storeComputedStringWidth(String text, CallbackInfoReturnable<Float> cir) {
        if (W00tConfig.get().isFontWidthCacheEnabled()) {
            this.w00t$widthCache.put(text, cir.getReturnValueF());
        }
    }

    @Inject(method = "stringWidth(Lnet/minecraft/util/FormattedCharSequence;)F", at = @At("HEAD"), cancellable = true)
    private void w00t$lookupCachedSeqWidth(FormattedCharSequence seq, CallbackInfoReturnable<Float> cir) {
        if (!W00tConfig.get().isFontWidthCacheEnabled()) {
            return;
        }
        float cached = this.w00t$widthCache.getSequence(seq);
        if (!Float.isNaN(cached)) {
            W00tStats.fontWidthCacheHits.increment();
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "stringWidth(Lnet/minecraft/util/FormattedCharSequence;)F", at = @At("RETURN"))
    private void w00t$storeComputedSeqWidth(FormattedCharSequence seq, CallbackInfoReturnable<Float> cir) {
        if (W00tConfig.get().isFontWidthCacheEnabled()) {
            this.w00t$widthCache.putSequence(seq, cir.getReturnValueF());
        }
    }

    @Inject(method = "stringWidth(Lnet/minecraft/network/chat/FormattedText;)F", at = @At("HEAD"), cancellable = true)
    private void w00t$delegatePlainLiteralComponentWidth(FormattedText text, CallbackInfoReturnable<Float> cir) {
        if (!W00tConfig.get().isFontWidthCacheEnabled()) {
            return;
        }
        if (text instanceof Component comp
                && comp.getSiblings().isEmpty()
                && comp.getStyle().isEmpty()
                && comp.getContents() instanceof PlainTextContents.LiteralContents lit) {
            cir.setReturnValue(this.stringWidth(lit.text()));
        }
    }
}
