import { MainTittle } from '../../MainTittle';
import { GuideText } from '../../GuideText';
import { ButtonApp } from '../../ButtonApp';
import { FaArrowRight } from 'react-icons/fa';

import './HeroSection.scss';

type HeroSectionProps = {
  // types...
};

const HeroSection = ({}: HeroSectionProps) => {
  return (
    <>
      <section className='hero-section hero-section_layout'>
        <article className='hero-section--content'>
          <div className='section-identity'>
            <GuideText guideText='Edición 01 · Para fans de otros mundos' />

            {/* <div className='hero-section--heading'> */}
            <MainTittle tittle='Colecciona tus ' emphasizeText='universos favoritos.' />
            {/* </div> */}

            <p className='hero-identity-text'>
              Figuras de anime, manga, libros de fantasía y tesoros geek
              para llevar las historias que amas más allá de la pantalla.
            </p>

            <div className='hero-section--action'>
              <ButtonApp
                buttonText='Explorar el catálogo'
                icon={<FaArrowRight />}
              />
            </div>
          </div>
        </article>

        <div className='hero-section--visual' aria-hidden='true'>
          <div className='hero-section--glow' />

          {/* cuervo */}
          <div className='hero-section--scene'>

            {/* Carta */}
            <div className='hero-section--letter'>
              <span className='hero-section--letter-symbol'>✦</span>
              <span className='hero-section--letter-line' />
              <span className='hero-section--letter-line short' />
              <span className='hero-section--letter-seal'>C</span>
            </div>

            {/* Cuervo */}
            <div className='hero-section--crow'>

              <div className='hero-section--crow-body'>
                <div className='hero-section--crow-wing' />
              </div>

              <div className='hero-section--crow-head'>
                <span className='hero-section--crow-eye' />
                <span className='hero-section--crow-beak' />
              </div>

              <div className='hero-section--crow-leg leg-one' />
              <div className='hero-section--crow-leg leg-two' />

            </div>

            {/* Partículas */}
            <span className='hero-section--particle particle-one'>✦</span>
            <span className='hero-section--particle particle-two'>·</span>
            <span className='hero-section--particle particle-three'>✧</span>

          </div>

          <span className='hero-section--orbit-label'>
            <span className='hero-section--status-dot' />
            ROBO PERFECTO
          </span>

          <span className='hero-section--universe-label'>
            ¡Te elijo!
          </span>
        </div>
      </section>
    </>
  );
};

export default HeroSection;
