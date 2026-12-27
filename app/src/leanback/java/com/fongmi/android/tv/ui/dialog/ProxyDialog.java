package com.fongmi.android.tv.ui.dialog;

import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewbinding.ViewBinding;

import com.fongmi.android.tv.databinding.DialogProxyBinding;
import com.fongmi.android.tv.utils.ResUtil;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class ProxyDialog extends BaseDialog {

    private DialogProxyBinding binding;
    private Listener listener;
    private String addr;

    public interface Listener {
        void onConfirm(String addr);
    }

    public static ProxyDialog create(FragmentActivity activity) {
        return new ProxyDialog();
    }

    public ProxyDialog set(String addr) {
        this.addr = addr == null ? "" : addr;
        return this;
    }

    public ProxyDialog listener(Listener listener) {
        this.listener = listener;
        return this;
    }

    public void show(FragmentActivity activity) {
        for (Fragment f : activity.getSupportFragmentManager().getFragments()) if (f instanceof BottomSheetDialogFragment) return;
        show(activity.getSupportFragmentManager(), null);
    }

    @Override
    protected ViewBinding getBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return binding = DialogProxyBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.addr.setText(addr);
    }

    @Override
    protected void initEvent() {
        binding.positive.setOnClickListener(this::onConfirm);
        binding.addr.setOnEditorActionListener(this::onDone);
    }

    private void onConfirm(View view) {
        if (listener != null) listener.onConfirm(binding.addr.getText().toString().trim());
        dismiss();
    }

    private boolean onDone(TextView view, int actionId, KeyEvent event) {
        if (actionId == EditorInfo.IME_ACTION_DONE) binding.positive.performClick();
        return true;
    }

    @Override
    public void onResume() {
        super.onResume();
        getDialog().getWindow().setLayout(ResUtil.dp2px(280), -1);
    }
}
