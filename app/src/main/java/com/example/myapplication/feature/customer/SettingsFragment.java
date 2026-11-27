package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.myapplication.R;
import com.example.myapplication.core.session.ThemePrefs;

/**
 * Fragment cài đặt Giao diện: chọn Sáng / Tối / Theo hệ thống (Dark Mode).
 * Được nhúng trong {@link SettingsActivity} qua FragmentManager.
 */
public class SettingsFragment extends Fragment {

    private ImageView checkSystem;
    private ImageView checkLight;
    private ImageView checkDark;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View back = view.findViewById(R.id.settingsBack);
        if (back != null) back.setOnClickListener(v -> requireActivity().finish());

        checkSystem = view.findViewById(R.id.checkSystem);
        checkLight = view.findViewById(R.id.checkLight);
        checkDark = view.findViewById(R.id.checkDark);

        view.findViewById(R.id.rowSystem).setOnClickListener(v -> choose(ThemePrefs.MODE_SYSTEM));
        view.findViewById(R.id.rowLight).setOnClickListener(v -> choose(ThemePrefs.MODE_LIGHT));
        view.findViewById(R.id.rowDark).setOnClickListener(v -> choose(ThemePrefs.MODE_DARK));

        reflect(ThemePrefs.getMode(requireContext()));
    }

    private void choose(int mode) {
        reflect(mode);
        // Lưu + áp dụng; Activity sẽ tự tạo lại để đổi theme ngay lập tức.
        ThemePrefs.setMode(requireContext(), mode);
    }

    /** Hiện dấu tích trên lựa chọn đang bật. */
    private void reflect(int mode) {
        checkSystem.setVisibility(mode == ThemePrefs.MODE_SYSTEM ? View.VISIBLE : View.INVISIBLE);
        checkLight.setVisibility(mode == ThemePrefs.MODE_LIGHT ? View.VISIBLE : View.INVISIBLE);
        checkDark.setVisibility(mode == ThemePrefs.MODE_DARK ? View.VISIBLE : View.INVISIBLE);
    }
}
