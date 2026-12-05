import React from 'react';
import { CabSpeakerLayout, CenasCategory, DspEffectKind, GearType } from '../../model/rigModels';
import {
  CabSpeaker4x12Icon,
  ComboAmpIcon,
  DspFxIcon,
  HeadAmpIcon,
  OctaverIcon,
  ProCoRatIcon,
  RigStackIcon,
  StompBoxIcon,
  WhammyIcon,
} from '../../components/HardwareIcons';

interface CategoryIconProps {
  category: CenasCategory;
  color: string;
  size?: number;
  speakerLayout?: CabSpeakerLayout;
  gearType?: GearType;
  dspKind?: DspEffectKind | null;
}

export const CategoryIcon: React.FC<CategoryIconProps> = ({
  category,
  color,
  size = 18,
  speakerLayout,
  gearType,
  dspKind,
}) => {
  switch (category) {
    case CenasCategory.PEDAL:
      return gearType === GearType.DISTORTION_HIGH_GAIN ? (
        <ProCoRatIcon size={size} color={color} />
      ) : (
        <StompBoxIcon size={size} color={color} />
      );
    case CenasCategory.AMP:
      return <ComboAmpIcon size={size} color={color} />;
    case CenasCategory.HEAD:
      return <HeadAmpIcon size={size} color={color} />;
    case CenasCategory.CAB_IR:
      return <CabSpeaker4x12Icon size={size} color={color} speakerLayout={speakerLayout} />;
    case CenasCategory.RIG:
      return <RigStackIcon size={size} color={color} />;
    case CenasCategory.DSP:
      if (dspKind === DspEffectKind.WHAMMY || gearType === GearType.WHAMMY) {
        return <WhammyIcon size={size} color={color} />;
      }
      if (dspKind === DspEffectKind.OCTAVER || gearType === GearType.OCTAVER) {
        return <OctaverIcon size={size} color={color} />;
      }
      return <DspFxIcon size={size} color={color} />;
  }
};
