# AdsManager.finishAdActivity sets this private field via reflection so Unity's
# DisplayRecoverer does not reopen an auto-closed ad. Unity's consumer rules leave
# com.unity3d.ads.adplayer.* shrinkable, so R8 renames the field in minified builds.
-keepclassmembers class com.unity3d.ads.adplayer.FullScreenWebViewDisplay {
    *** finishRequestedBySdk;
}
